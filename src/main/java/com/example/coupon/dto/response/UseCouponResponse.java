package com.example.coupon.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Result of a coupon redemption")
public record UseCouponResponse(

        @Schema(description = "Coupon code that was applied", example = "WIOSNA2026")
        String code,

        @Schema(description = "ID of the user who applied the coupon", example = "user-abc-123")
        String userId,

        @Schema(description = "Human-readable confirmation message", example = "The discount code has been successfully applied.")
        String message
) {}
