package com.example.coupon.exception.response.code;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Getter
@RequiredArgsConstructor
public enum GlobalResponseCode implements ResponseCode {

    E00000("Bad Request", BAD_REQUEST),
    E00001("Forbidden", FORBIDDEN),
    E00002("Not found", NOT_FOUND),
    E00003("An unexpected error occurred", INTERNAL_SERVER_ERROR);

    private final String message;
    private final HttpStatus httpStatus;

    @Override
    public String getCode() {
        return name();
    }
}
