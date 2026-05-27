package com.example.coupon.geolocation;

import com.example.coupon.geolocation.ipapi.IpApiGeoLocationClient;
import com.example.coupon.geolocation.properties.GeoLocationProperties;
import com.neovisionaries.i18n.CountryCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import static java.util.Objects.nonNull;

@Slf4j
@Service
@RequiredArgsConstructor
public class CachingGeoLocationService implements GeoLocationPort {

    private static final String CACHE_KEY_PREFIX = "geo:country:";

    private final IpApiGeoLocationClient geoLocationClient;
    private final StringRedisTemplate redisTemplate;
    private final GeoLocationProperties geoLocationProperties;

    @Override
    public CountryCode getCountryCode(String ipAddress) {
        String cached = readFromCache(ipAddress);

        if (nonNull(cached)) {
            log.debug("Geo-location cache hit: ip={} country={}", ipAddress, cached);
            return CountryCode.valueOf(cached);
        }

        CountryCode countryCode = geoLocationClient.resolveCountryCode(ipAddress);

        writeToCache(ipAddress, countryCode);

        return countryCode;
    }

    private String readFromCache(String ipAddress) {
        try {
            return redisTemplate.opsForValue()
                                .get(CACHE_KEY_PREFIX + ipAddress);
        } catch (Exception ex) {
            log.warn("Redis read failed: key={} reason={}", CACHE_KEY_PREFIX + ipAddress, ex.getMessage());
            return null;
        }
    }

    private void writeToCache(String ipAddress, CountryCode countryCode) {
        try {
            redisTemplate.opsForValue()
                         .set(CACHE_KEY_PREFIX + ipAddress, countryCode.toString(), geoLocationProperties.getCacheTtl());
        } catch (Exception ex) {
            log.warn("Redis write failed: key={} reason={}", CACHE_KEY_PREFIX + ipAddress, ex.getMessage());
        }
    }
}
