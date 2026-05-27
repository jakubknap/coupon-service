package com.example.coupon.geolocation.ipapi;

import com.example.coupon.exception.domain.GeoLocationException;
import com.example.coupon.geolocation.properties.GeoLocationProperties;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.neovisionaries.i18n.CountryCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IpApiGeoLocationClientTest {

    private static final String PUBLIC_IP = "1.2.3.4";
    private static final String ANY_IP_PATTERN = "/json/.*";

    private WireMockServer wireMock;
    private IpApiGeoLocationClient client;

    @Mock
    private GeoLocationProperties properties;

    @BeforeEach
    void setUp() {
        wireMock = new WireMockServer(WireMockConfiguration.options()
                                                           .dynamicPort());
        wireMock.start();

        when(properties.getUrl()).thenReturn("http://localhost:" + wireMock.port() + "/json");
        client = new IpApiGeoLocationClient(RestClient.builder()
                                                      .build(), properties);
    }

    @AfterEach
    void tearDown() {
        wireMock.stop();
    }

    @Test
    void resolveCountryCode_successResponse_returnsCountryCode() {
        // given
        wireMock.stubFor(get(urlPathMatching("/json/" + PUBLIC_IP)).willReturn(okJson("""
                                                                                              {
                                                                                                "status": "success",
                                                                                                "countryCode": "PL"
                                                                                              }
                                                                                              """)));

        // when
        CountryCode result = client.resolveCountryCode(PUBLIC_IP);

        // then
        assertThat(result).isEqualTo(CountryCode.PL);
    }

    @Test
    void resolveCountryCode_failStatus_throwsGeoLocationException() {
        // given
        wireMock.stubFor(get(urlPathMatching(ANY_IP_PATTERN)).willReturn(okJson("""
                                                                                        {
                                                                                          "status": "fail",
                                                                                          "message": "private range"
                                                                                        }
                                                                                        """)));

        // when / then
        assertThatThrownBy(() -> client.resolveCountryCode(PUBLIC_IP)).isInstanceOf(GeoLocationException.class);
    }

    @Test
    void resolveCountryCode_emptyBody_throwsGeoLocationException() {
        // given
        wireMock.stubFor(get(urlPathMatching(ANY_IP_PATTERN)).willReturn(aResponse().withHeader("Content-Type", "application/json")
                                                                                    .withBody("")));

        // when / then
        assertThatThrownBy(() -> client.resolveCountryCode(PUBLIC_IP)).isInstanceOf(GeoLocationException.class);
    }

    @Test
    void resolveCountryCode_missingCountryCode_throwsGeoLocationException() {
        // given
        wireMock.stubFor(get(urlPathMatching(ANY_IP_PATTERN)).willReturn(okJson("""
                                                                                        {
                                                                                          "status": "success"
                                                                                        }
                                                                                        """)));

        // when / then
        assertThatThrownBy(() -> client.resolveCountryCode(PUBLIC_IP)).isInstanceOf(GeoLocationException.class);
    }

    @Test
    void resolveCountryCode_undefinedCountryCode_throwsGeoLocationException() {
        // given
        wireMock.stubFor(get(urlPathMatching(ANY_IP_PATTERN)).willReturn(okJson("""
                                                                                        {
                                                                                          "status": "success",
                                                                                          "countryCode": "UNDEFINED"
                                                                                        }
                                                                                        """)));

        // when / then
        assertThatThrownBy(() -> client.resolveCountryCode(PUBLIC_IP)).isInstanceOf(GeoLocationException.class);
    }

    @Test
    void resolveCountryCode_serverError_throwsGeoLocationException() {
        // given
        wireMock.stubFor(get(urlPathMatching(ANY_IP_PATTERN)).willReturn(serverError()));

        // when / then
        assertThatThrownBy(() -> client.resolveCountryCode(PUBLIC_IP)).isInstanceOf(GeoLocationException.class);
    }

    @Test
    void resolveCountryCode_timeout_throwsGeoLocationException() {
        // given
        wireMock.stubFor(get(urlPathMatching(ANY_IP_PATTERN)).willReturn(aResponse().withFixedDelay(5000)
                                                                                    .withStatus(200)
                                                                                    .withHeader("Content-Type", "application/json")
                                                                                    .withBody("""
                                                                                                      {
                                                                                                        "status": "success",
                                                                                                        "countryCode": "PL"
                                                                                                      }
                                                                                                      """)));
        RestClient timeoutClient = RestClient.builder()
                                             .requestFactory(new SimpleClientHttpRequestFactory() {{
                                                 setConnectTimeout(1000);
                                                 setReadTimeout(1000);
                                             }})
                                             .build();

        IpApiGeoLocationClient timeoutClientInstance = new IpApiGeoLocationClient(timeoutClient, properties);

        // when / then
        assertThatThrownBy(() -> timeoutClientInstance.resolveCountryCode(PUBLIC_IP)).isInstanceOf(GeoLocationException.class);
    }

    @Test
    void resolveCountryCode_malformedJson_throwsGeoLocationException() {
        // given
        wireMock.stubFor(get(urlPathMatching(ANY_IP_PATTERN)).willReturn(okJson("""
                                                                                        {
                                                                                          invalid-json
                                                                                        }
                                                                                        """)));

        // when / then
        assertThatThrownBy(() -> client.resolveCountryCode(PUBLIC_IP)).isInstanceOf(GeoLocationException.class);
    }
}
