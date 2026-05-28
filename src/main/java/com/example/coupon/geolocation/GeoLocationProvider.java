package com.example.coupon.geolocation;

import com.neovisionaries.i18n.CountryCode;

public interface GeoLocationProvider {

    CountryCode resolveCountryCode(String ipAddress);
}
