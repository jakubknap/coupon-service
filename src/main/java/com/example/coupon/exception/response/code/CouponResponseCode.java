package com.example.coupon.exception.response.code;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;

@Getter
@RequiredArgsConstructor
public enum CouponResponseCode implements ResponseCode {

    E01000("Coupon not found", NOT_FOUND),
    E01001("Coupon already used", UNPROCESSABLE_CONTENT),
    E01002("Coupon exhausted", UNPROCESSABLE_CONTENT),
    E01003("Coupon code already exists", CONFLICT),
    E01004("Coupon not available in your country", FORBIDDEN);

    private final String message;
    private final HttpStatus httpStatus;

    @Override
    public String getCode() {
        return name();
    }
}
