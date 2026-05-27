package com.example.coupon.exception.domain;

import com.example.coupon.exception.dto.FieldError;
import com.example.coupon.exception.response.code.ResponseCode;
import lombok.Getter;

import java.util.Set;

@Getter
public class ValidationException extends RuntimeException {

    private final ResponseCode errorCode;
    private final Set<FieldError> errors;

    public ValidationException(ResponseCode errorCode, Set<FieldError> errors) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
        this.errors = errors;
    }
}
