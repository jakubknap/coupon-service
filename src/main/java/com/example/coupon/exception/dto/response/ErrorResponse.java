package com.example.coupon.exception.dto.response;

import com.example.coupon.exception.dto.FieldError;
import com.example.coupon.exception.response.code.ResponseCode;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;
import static java.util.UUID.randomUUID;

@Getter
@JsonInclude(NON_NULL)
@Schema(description = "Error response body")
public class ErrorResponse {

    @Schema(description = "HTTP status", example = "404 NOT_FOUND")
    private final HttpStatus httpStatus;

    @Schema(description = "Error code", example = "E00006")
    private final ResponseCode errorCode;

    @Schema(description = "Human-readable error message", example = "Unable to determine location at the moment")
    private final String message;

    @Schema(description = "Timestamp of the error")
    private final Instant timestamp;

    @Schema(description = "Correlation identifier for troubleshooting and request tracking", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private final UUID traceId;

    @Schema(description = "Field-level validation errors")
    private final Set<FieldError> fieldErrors;

    public ErrorResponse(ResponseCode errorCode) {
        this.httpStatus = errorCode.getHttpStatus();
        this.errorCode = errorCode;
        this.message = errorCode.getMessage();
        this.timestamp = Instant.now();
        this.traceId = randomUUID();
        this.fieldErrors = null;
    }

    public ErrorResponse(ResponseCode errorCode, String message) {
        this.httpStatus = errorCode.getHttpStatus();
        this.errorCode = errorCode;
        this.message = message;
        this.timestamp = Instant.now();
        this.traceId = randomUUID();
        this.fieldErrors = null;
    }

    public ErrorResponse(ResponseCode errorCode, Set<FieldError> fieldErrors) {
        this.httpStatus = errorCode.getHttpStatus();
        this.errorCode = errorCode;
        this.message = errorCode.getMessage();
        this.timestamp = Instant.now();
        this.traceId = randomUUID();
        this.fieldErrors = fieldErrors;
    }

    public ResponseEntity<ErrorResponse> toResponseEntity() {
        return new ResponseEntity<>(this, this.httpStatus);
    }
}
