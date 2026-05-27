package com.example.coupon.util;

import jakarta.servlet.http.HttpServletRequest;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.net.InetAddress;
import java.net.UnknownHostException;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

@Slf4j
@UtilityClass
public class IpUtil {

    /**
     * Extracts the client IP address from the incoming HTTP request.
     *
     * @param request current HTTP request
     * @return resolved client IP address
     */
    public static String extractClientIp(HttpServletRequest request) {
        String ip = extractFirstIp(request.getHeader("X-Forwarded-For"));

        if (!isInvalidIp(ip)) {
            log.debug("Resolved client IP from X-Forwarded-For header: {}", ip);
            return ip;
        }

        ip = request.getHeader("X-Real-IP");

        if (!isInvalidIp(ip)) {
            log.debug("Resolved client IP from X-Real-IP header: {}", ip);
            return ip;
        }

        ip = request.getRemoteAddr();

        log.debug("Resolved client IP from remote address: {}", ip);
        return ip;
    }

    /**
     * Determines whether the provided IP address is private,
     * loopback, link-local, or any-local.
     *
     * @param ipAddress IP address to validate
     * @return {@code true} if the address is internal/non-public,
     * otherwise {@code false}
     */
    public static boolean isPrivateOrLoopback(String ipAddress) {
        if (isInvalidIp(ipAddress)) {
            return false;
        }

        try {
            InetAddress address = InetAddress.getByName(ipAddress);
            boolean result = address.isLoopbackAddress() || address.isSiteLocalAddress() || address.isLinkLocalAddress() || address.isAnyLocalAddress();

            log.debug("IP [{}] classified as private/internal: {}", ipAddress, result);

            return result;
        } catch (UnknownHostException e) {
            log.warn("Failed to parse IP address: {}", ipAddress);
            return false;
        }
    }

    private static String extractFirstIp(String ip) {
        if (nonNull(ip) && ip.contains(",")) {
            return ip.split(",")[0].trim();
        }
        return ip;
    }

    private static boolean isInvalidIp(String ip) {
        return isNull(ip) || ip.isBlank() || "unknown".equalsIgnoreCase(ip);
    }
}
