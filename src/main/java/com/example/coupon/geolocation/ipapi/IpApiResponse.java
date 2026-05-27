package com.example.coupon.geolocation.ipapi;

import com.neovisionaries.i18n.CountryCode;

/**
 * Response DTO for ip-api.com JSON endpoint.
 * Example: {"status":"success","countryCode":"PL"}
 */
record IpApiResponse(IpApiStatus status, String message, CountryCode countryCode) {

    boolean isSuccess() {
        return status == IpApiStatus.SUCCESS;
    }
}
