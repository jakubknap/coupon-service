package com.example.coupon.exception.response.code;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;

@Getter
@RequiredArgsConstructor
public enum GeoLocationResponseCode implements ResponseCode {

    E02000("Unable to determine your location. Please try again later.", SERVICE_UNAVAILABLE),
    E02001("Cannot determine country for private or loopback IP address", UNPROCESSABLE_CONTENT);

    private final String message;
    private final HttpStatus httpStatus;

    @Override
    public String getCode() {
        return name();
    }
}
