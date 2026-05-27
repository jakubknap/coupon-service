package com.example.coupon.exception.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Validation error for a specific request field")
public record FieldError(

        @Schema(description = "Name of the field that failed validation", example = "email")
        String field,

        @Schema(description = "Validation error message", example = "must be a valid email address")
        String message
) {}
