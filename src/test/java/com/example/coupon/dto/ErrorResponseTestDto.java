package com.example.coupon.dto;

import com.example.coupon.exception.dto.FieldError;
import com.example.coupon.exception.response.code.ResponseCode;
import org.springframework.http.HttpStatus;

import java.util.Set;

public record ErrorResponseTestDto(HttpStatus httpStatus, String errorCode, String message, Set<FieldError> fieldErrors) {

    public static ErrorResponseTestDto of(ResponseCode errorCode) {
        return new ErrorResponseTestDto(errorCode.getHttpStatus(), errorCode.getCode(), errorCode.getMessage(), null);
    }

    public static ErrorResponseTestDto of(ResponseCode errorCode, Set<FieldError> fieldErrors) {
        return new ErrorResponseTestDto(errorCode.getHttpStatus(), errorCode.getCode(), errorCode.getMessage(), fieldErrors);
    }
}
