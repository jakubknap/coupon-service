package com.example.coupon.dto.request;

import com.example.coupon.validation.CouponCode;
import com.example.coupon.validation.UserId;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Request to use a coupon")
public record UseCouponRequest(

        @CouponCode
        @Schema(description = "The coupon code to redeem", example = "WIOSNA2026")
        String code,

        @UserId
        @Schema(description = "Unique identifier of the user redeeming the coupon", example = "user-abc-123")
        String userId
) {}
