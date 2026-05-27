package com.example.coupon.exception.domain;

import com.example.coupon.exception.response.code.ResponseCode;
import lombok.Getter;

@Getter
public class CouponException extends RuntimeException {

    private final ResponseCode errorCode;

    public CouponException(ResponseCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
}
