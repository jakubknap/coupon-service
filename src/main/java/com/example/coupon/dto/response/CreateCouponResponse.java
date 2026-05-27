package com.example.coupon.dto.response;

import com.neovisionaries.i18n.CountryCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Response after successfully creating a coupon")
public record CreateCouponResponse(

        @Schema(description = "Coupon unique identifier", example = "4248a9bb-a1ba-4367-99f7-7a0045c6c19f")
        UUID uuid,

        @Schema(description = "Unique coupon code", example = "WIOSNA2026")
        String code,

        @Schema(description = "Maximum allowed uses", example = "100")
        Long maxUsages,

        @Schema(description = "ISO 3166-1 alpha-2 country code", example = "PL")
        CountryCode country,

        @Schema(description = "Coupon creation timestamp", example = "2026-05-25T12:34:56.123Z")
        Instant createdAt
) {}
