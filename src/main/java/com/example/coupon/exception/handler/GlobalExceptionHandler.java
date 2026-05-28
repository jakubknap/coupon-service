package com.example.coupon.exception.handler;

import com.example.coupon.exception.domain.ValidationException;
import com.example.coupon.exception.dto.FieldError;
import com.example.coupon.exception.dto.response.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Set;

import static com.example.coupon.exception.mapper.ValidationErrorMapper.mapBindingResult;
import static com.example.coupon.exception.response.code.GlobalResponseCode.E00000;
import static com.example.coupon.exception.response.code.GlobalResponseCode.E00003;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleException(MethodArgumentNotValidException ex) {
        Set<FieldError> errors = mapBindingResult(ex.getBindingResult());
        ErrorResponse errorResponse = new ErrorResponse(E00000, errors);
        log.warn("Validation error: traceId={} message={} fields={}", errorResponse.getTraceId(), ex.getMessage(), errors);
        return errorResponse.toResponseEntity();
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleException(ValidationException ex) {
        Set<FieldError> errors = ex.getErrors();
        ErrorResponse errorResponse = new ErrorResponse(E00000, errors);
        log.warn("Custom validation error: traceId={} message={} fields={}", errorResponse.getTraceId(), ex.getMessage(), errors);
        return errorResponse.toResponseEntity();
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleException(HttpMessageNotReadableException ex) {
        ErrorResponse errorResponse = new ErrorResponse(E00000);
        log.warn("Unreadable request body: traceId={} message={}", errorResponse.getTraceId(), ex.getMessage());
        return errorResponse.toResponseEntity();
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleException(HttpRequestMethodNotSupportedException ex) {
        ErrorResponse errorResponse = new ErrorResponse(E00000, "Unsupported request method");
        log.warn("Unsupported HTTP method: traceId={} method={} message={}", errorResponse.getTraceId(), ex.getMethod(), ex.getMessage());
        return errorResponse.toResponseEntity();
    }

    @ExceptionHandler({
            MissingPathVariableException.class,
            MethodArgumentTypeMismatchException.class,
            HttpMessageConversionException.class
    })
    public ResponseEntity<ErrorResponse> handle(Exception ex) {
        ErrorResponse errorResponse = new ErrorResponse(E00000);
        log.warn("Web layer error: traceId={} type={} message={}", errorResponse.getTraceId(), ex.getClass().getSimpleName(), ex.getMessage());
        return errorResponse.toResponseEntity();
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handle(NoResourceFoundException ex) {
        ErrorResponse errorResponse = new ErrorResponse(E00000);
        log.debug("Resource not found: traceId={} path={} message={}", errorResponse.getTraceId(), ex.getResourcePath(), ex.getMessage());
        return errorResponse.toResponseEntity();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception ex) {
        ErrorResponse errorResponse = new ErrorResponse(E00003);
        log.error("Unexpected exception: traceId={} message={}", errorResponse.getTraceId(), ex.getMessage(), ex);
        return errorResponse.toResponseEntity();
    }
}
