package com.example.coupon.util;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IpUtilTest {

    @Test
    void shouldReturnFirstIpFromXForwardedFor() {
        // given
        HttpServletRequest request = mock(HttpServletRequest.class);

        when(request.getHeader("X-Forwarded-For")).thenReturn("192.168.1.1, 10.0.0.1");

        // when
        String result = IpUtil.extractClientIp(request);

        // then
        assertThat(result).isEqualTo("192.168.1.1");
    }

    @Test
    void shouldReturnSingleIpFromXForwardedFor() {
        // given
        HttpServletRequest request = mock(HttpServletRequest.class);

        when(request.getHeader("X-Forwarded-For")).thenReturn("192.168.1.1");

        // when
        String result = IpUtil.extractClientIp(request);

        // then
        assertThat(result).isEqualTo("192.168.1.1");
    }

    @Test
    void shouldFallbackToXRealIpWhenXForwardedForIsNull() {
        // given
        HttpServletRequest request = mock(HttpServletRequest.class);

        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getHeader("X-Real-IP")).thenReturn("10.10.10.10");

        // when
        String result = IpUtil.extractClientIp(request);

        // then
        assertThat(result).isEqualTo("10.10.10.10");
    }

    @Test
    void shouldFallbackToXRealIpWhenXForwardedForIsBlank() {
        // given
        HttpServletRequest request = mock(HttpServletRequest.class);

        when(request.getHeader("X-Forwarded-For")).thenReturn(" ");
        when(request.getHeader("X-Real-IP")).thenReturn("10.10.10.10");

        // when
        String result = IpUtil.extractClientIp(request);

        // then
        assertThat(result).isEqualTo("10.10.10.10");
    }

    @Test
    void shouldFallbackToXRealIpWhenXForwardedForIsUnknown() {
        // given
        HttpServletRequest request = mock(HttpServletRequest.class);

        when(request.getHeader("X-Forwarded-For")).thenReturn("unknown");
        when(request.getHeader("X-Real-IP")).thenReturn("10.10.10.10");

        // when
        String result = IpUtil.extractClientIp(request);

        // then
        assertThat(result).isEqualTo("10.10.10.10");
    }

    @Test
    void shouldFallbackToRemoteAddrWhenHeadersAreInvalid() {
        // given
        HttpServletRequest request = mock(HttpServletRequest.class);

        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getHeader("X-Real-IP")).thenReturn("unknown");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        // when
        String result = IpUtil.extractClientIp(request);

        // then
        assertThat(result).isEqualTo("127.0.0.1");
    }

    @Test
    void shouldFallbackToRemoteAddrWhenXRealIpIsBlank() {
        // given
        HttpServletRequest request = mock(HttpServletRequest.class);

        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getHeader("X-Real-IP")).thenReturn(" ");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        // when
        String result = IpUtil.extractClientIp(request);

        // then
        assertThat(result).isEqualTo("127.0.0.1");
    }

    @Test
    void shouldPreferXForwardedFor() {
        // given
        HttpServletRequest request = mock(HttpServletRequest.class);

        when(request.getHeader("X-Forwarded-For")).thenReturn("1.1.1.1");
        when(request.getHeader("X-Real-IP")).thenReturn("2.2.2.2");
        when(request.getRemoteAddr()).thenReturn("3.3.3.3");

        // when
        String result = IpUtil.extractClientIp(request);

        // then
        assertThat(result).isEqualTo("1.1.1.1");
    }

    @Test
    void shouldPreferXRealIpOverRemoteAddr() {
        // given
        HttpServletRequest request = mock(HttpServletRequest.class);

        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getHeader("X-Real-IP")).thenReturn("2.2.2.2");
        when(request.getRemoteAddr()).thenReturn("3.3.3.3");

        // when
        String result = IpUtil.extractClientIp(request);

        // then
        assertThat(result).isEqualTo("2.2.2.2");
    }

    @Test
    void shouldFallbackToRemoteAddrWhenXRealIpIsUnknown() {
        // given
        HttpServletRequest request = mock(HttpServletRequest.class);

        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getHeader("X-Real-IP")).thenReturn("unknown");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        // when
        String result = IpUtil.extractClientIp(request);

        // then
        assertThat(result).isEqualTo("127.0.0.1");
    }

    @Test
    void shouldTreatUnknownCaseInsensitive() {
        // given
        HttpServletRequest request = mock(HttpServletRequest.class);

        when(request.getHeader("X-Forwarded-For")).thenReturn("UNKNOWN");
        when(request.getHeader("X-Real-IP")).thenReturn("10.10.10.10");

        // when
        String result = IpUtil.extractClientIp(request);

        // then
        assertThat(result).isEqualTo("10.10.10.10");
    }

    @Test
    void shouldTrimFirstIpFromXForwardedFor() {
        // given
        HttpServletRequest request = mock(HttpServletRequest.class);

        when(request.getHeader("X-Forwarded-For")).thenReturn(" 192.168.1.1 , 10.0.0.1 ");

        // when
        String result = IpUtil.extractClientIp(request);

        // then
        assertThat(result).isEqualTo("192.168.1.1");
    }

    @Test
    void shouldReturnRemoteAddrWhenAllHeadersAreNull() {
        // given
        HttpServletRequest request = mock(HttpServletRequest.class);

        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getHeader("X-Real-IP")).thenReturn(null);
        when(request.getRemoteAddr()).thenReturn("8.8.8.8");

        // when
        String result = IpUtil.extractClientIp(request);

        // then
        assertThat(result).isEqualTo("8.8.8.8");
    }

    @Test
    void shouldRecognizeLoopbackIpv4AsPrivate() {
        // when
        boolean result = IpUtil.isPrivateOrLoopback("127.0.0.1");

        // then
        assertThat(result).isTrue();
    }

    @Test
    void shouldRecognizeLoopbackIpv6AsPrivate() {
        // when
        boolean result = IpUtil.isPrivateOrLoopback("::1");

        // then
        assertThat(result).isTrue();
    }

    @Test
    void shouldRecognizePrivate10Range() {
        // when
        boolean result = IpUtil.isPrivateOrLoopback("10.0.0.5");

        // then
        assertThat(result).isTrue();
    }

    @Test
    void shouldRecognizePrivate192Range() {
        // when
        boolean result = IpUtil.isPrivateOrLoopback("192.168.1.100");

        // then
        assertThat(result).isTrue();
    }

    @Test
    void shouldRecognizePrivate172Range() {
        // when
        boolean result = IpUtil.isPrivateOrLoopback("172.20.10.5");

        // then
        assertThat(result).isTrue();
    }

    @Test
    void shouldRecognizeLinkLocalAddressAsPrivate() {
        // when
        boolean result = IpUtil.isPrivateOrLoopback("169.254.1.1");

        // then
        assertThat(result).isTrue();
    }

    @Test
    void shouldReturnFalseForPublicIp() {
        // when
        boolean result = IpUtil.isPrivateOrLoopback("8.8.8.8");

        // then
        assertThat(result).isFalse();
    }

    @Test
    void shouldReturnFalseForInvalidIp() {
        // when
        boolean result = IpUtil.isPrivateOrLoopback("invalid-ip");

        // then
        assertThat(result).isFalse();
    }

    @Test
    void shouldReturnFalseForBlankIp() {
        // when
        boolean result = IpUtil.isPrivateOrLoopback(" ");

        // then
        assertThat(result).isFalse();
    }

    @Test
    void shouldReturnFalseForNullIp() {
        // when
        boolean result = IpUtil.isPrivateOrLoopback(null);

        // then
        assertThat(result).isFalse();
    }
}
