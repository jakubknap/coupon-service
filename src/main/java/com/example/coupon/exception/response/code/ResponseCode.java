package com.example.coupon.exception.response.code;

import org.springframework.http.HttpStatus;

public interface ResponseCode {

    String getCode();

    String getMessage();

    HttpStatus getHttpStatus();
}
