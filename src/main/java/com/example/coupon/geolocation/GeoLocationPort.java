package com.example.coupon.geolocation;

import com.neovisionaries.i18n.CountryCode;

public interface GeoLocationPort {

    /**
     * Resolves the country for a given IP address.
     *
     * @param ipAddress the IP address to look up
     * @return the resolved {@link CountryCode}
     * @throws com.example.coupon.exception.domain.GeoLocationException if the country cannot be determined (e.g. private IP without fallback configured, API unavailable)
     */
    CountryCode getCountryCode(String ipAddress);
}
