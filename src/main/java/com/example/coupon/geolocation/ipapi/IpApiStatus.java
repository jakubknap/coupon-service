package com.example.coupon.geolocation.ipapi;

import com.fasterxml.jackson.annotation.JsonProperty;

enum IpApiStatus {

    @JsonProperty("success")
    SUCCESS,

    @JsonProperty("fail")
    FAIL
}
