package com.example.coupon.exception.handler;

import com.example.coupon.exception.domain.CouponException;
import com.example.coupon.exception.domain.GeoLocationException;
import com.example.coupon.exception.dto.response.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import static org.springframework.core.Ordered.HIGHEST_PRECEDENCE;

@Slf4j
@RestControllerAdvice
@Order(HIGHEST_PRECEDENCE)
public class BusinessExceptionHandler {

    @ExceptionHandler(CouponException.class)
    public ResponseEntity<ErrorResponse> handleException(CouponException ex) {
        ErrorResponse errorResponse = new ErrorResponse(ex.getErrorCode());
        log.warn("Coupon business error: code={} message={} traceId={}", ex.getErrorCode().getCode(), ex.getMessage(), errorResponse.getTraceId());
        return errorResponse.toResponseEntity();
    }

    @ExceptionHandler(GeoLocationException.class)
    public ResponseEntity<ErrorResponse> handleException(GeoLocationException ex) {
        ErrorResponse errorResponse = new ErrorResponse(ex.getErrorCode());
        log.warn("Geo-location error: code={} message={} traceId={}", ex.getErrorCode().getCode(), ex.getMessage(), errorResponse.getTraceId());
        return errorResponse.toResponseEntity();
    }
}
