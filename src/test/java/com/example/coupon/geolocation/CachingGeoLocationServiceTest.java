package com.example.coupon.geolocation;

import com.example.coupon.exception.domain.GeoLocationException;
import com.example.coupon.geolocation.ipapi.IpApiGeoLocationClient;
import com.example.coupon.geolocation.properties.GeoLocationProperties;
import com.neovisionaries.i18n.CountryCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static com.example.coupon.exception.response.code.GeoLocationResponseCode.E02000;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CachingGeoLocationServiceTest {

    private static final String IP = "1.2.3.4";
    private static final String CACHE_KEY = "geo:country:" + IP;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private GeoLocationProperties properties;

    @Mock
    private IpApiGeoLocationClient geoLocationClient;

    @InjectMocks
    private CachingGeoLocationService service;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void getCountryCode_cacheHit_returnsCachedValueWithoutCallingClient() {
        // given
        when(valueOperations.get(CACHE_KEY)).thenReturn("PL");

        // when
        CountryCode result = service.getCountryCode(IP);

        // then
        assertThat(result).isEqualTo(CountryCode.PL);
        verifyNoInteractions(geoLocationClient);
    }

    @Test
    void getCountryCode_cacheMiss_callsClientAndWritesToCache() {
        // given
        when(valueOperations.get(CACHE_KEY)).thenReturn(null);
        when(geoLocationClient.resolveCountryCode(IP)).thenReturn(CountryCode.PL);
        when(properties.getCacheTtl()).thenReturn(Duration.ofHours(1));

        // when
        CountryCode result = service.getCountryCode(IP);

        // then
        assertThat(result).isEqualTo(CountryCode.PL);
        verify(geoLocationClient).resolveCountryCode(IP);
        verify(valueOperations).set(CACHE_KEY, "PL", Duration.ofHours(1));
    }

    @Test
    void getCountryCode_redisReadFails_fallsBackToClient() {
        // given
        when(valueOperations.get(anyString())).thenThrow(new RuntimeException("Redis down"));
        when(geoLocationClient.resolveCountryCode(IP)).thenReturn(CountryCode.PL);

        // when
        CountryCode result = service.getCountryCode(IP);

        // then
        assertThat(result).isEqualTo(CountryCode.PL);
    }

    @Test
    void getCountryCode_redisWriteFails_stillReturnsCountryCode() {
        // given
        when(valueOperations.get(anyString())).thenReturn(null);
        when(geoLocationClient.resolveCountryCode(anyString())).thenReturn(CountryCode.PL);
        doThrow(new RuntimeException("Redis down")).when(valueOperations)
                                                   .set(anyString(), anyString(), any(Duration.class));

        // when
        CountryCode result = service.getCountryCode(IP);

        // then
        assertThat(result).isEqualTo(CountryCode.PL);
    }

    @Test
    void getCountryCode_clientThrows_propagatesException() {
        // given
        when(valueOperations.get(anyString())).thenReturn(null);
        when(geoLocationClient.resolveCountryCode(IP)).thenThrow(new GeoLocationException(E02000));

        // when / then
        assertThatThrownBy(() -> service.getCountryCode(IP)).isInstanceOf(GeoLocationException.class);
    }
}
