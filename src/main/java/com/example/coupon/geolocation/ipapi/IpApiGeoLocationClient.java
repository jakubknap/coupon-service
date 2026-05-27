package com.example.coupon.geolocation.ipapi;

import com.example.coupon.exception.domain.GeoLocationException;
import com.example.coupon.geolocation.GeoLocationPort;
import com.example.coupon.geolocation.properties.GeoLocationProperties;
import com.neovisionaries.i18n.CountryCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

import static com.example.coupon.exception.response.code.GeoLocationResponseCode.E02000;
import static com.example.coupon.exception.response.code.GeoLocationResponseCode.E02001;
import static com.example.coupon.util.IpUtil.isPrivateOrLoopback;
import static com.neovisionaries.i18n.CountryCode.UNDEFINED;
import static java.util.Objects.isNull;

/**
 * Geo-location adapter backed by <a href="http://ip-api.com">ip-api.com</a>.
 *
 * <p>Can be replaced by another provider by implementing {@link GeoLocationPort}
 * and swapping this bean.
 *
 * <h3>Private / loopback IP handling</h3>
 * Falls back to a configurable country code ({@code geo-location.private-ip-fallback-country}).
 * If no fallback is configured, throws {@link GeoLocationException}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IpApiGeoLocationClient {

    private static final String FIELDS_PARAM = "status,message,countryCode";

    private final RestClient restClient;
    private final GeoLocationProperties geoLocationProperties;

    public CountryCode resolveCountryCode(String ipAddress) {
        if (isPrivateOrLoopback(ipAddress)) {
            return resolvePrivateIp(ipAddress);
        }
        return fetchFromApi(ipAddress);
    }

    private CountryCode resolvePrivateIp(String ipAddress) {
        CountryCode fallback = geoLocationProperties.getPrivateIpFallbackCountry();

        if (isNull(fallback)) {
            log.warn("Private/loopback IP received with no fallback configured: ip={}", ipAddress);
            throw new GeoLocationException(E02001);
        }

        log.debug("Private IP mapped to fallback country: ip={} country={}", ipAddress, fallback);
        return fallback;
    }

    private CountryCode fetchFromApi(String ipAddress) {
        URI uri = UriComponentsBuilder.fromUriString(geoLocationProperties.getUrl())
                                      .path("/{ip}")
                                      .queryParam("fields", FIELDS_PARAM)
                                      .buildAndExpand(ipAddress)
                                      .toUri();

        try {
            IpApiResponse response = restClient.get()
                                               .uri(uri)
                                               .retrieve()
                                               .body(IpApiResponse.class);
            validateResponse(response, ipAddress);

            log.debug("Resolved country {} for IP {}", response.countryCode(), ipAddress);
            return response.countryCode();
        } catch (RestClientException ex) {
            log.error("Geo-location service unreachable for IP: {}", ipAddress, ex);
            throw new GeoLocationException(E02000);
        }
    }

    private void validateResponse(IpApiResponse response, String ipAddress) {
        if (isNull(response)) {
            log.error("Empty response from geo-location service for IP: {}", ipAddress);
            throw new GeoLocationException(E02000);
        }

        if (!response.isSuccess()) {
            log.error("Geo-location failed for IP {}: {}", ipAddress, response.message());
            throw new GeoLocationException(E02000);
        }

        CountryCode countryCode = response.countryCode();
        if (isNull(countryCode) || countryCode == UNDEFINED) {
            log.error("No country code returned for IP: {}", ipAddress);
            throw new GeoLocationException(E02000);
        }
    }
}
