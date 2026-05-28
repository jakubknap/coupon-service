package com.example.coupon.dto.request;

import com.example.coupon.validation.CouponCode;
import com.example.coupon.validation.ValidCountryCode;
import com.neovisionaries.i18n.CountryCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Request to create a new coupon")
public record CreateCouponRequest(

        @CouponCode
        @Schema(description = "Unique coupon code", example = "WIOSNA2026")
        String code,

        @ValidCountryCode
        @Schema(description = "ISO 3166-1 alpha-2 country code", example = "PL")
        CountryCode country,

        @NotNull
        @Min(1)
        @Schema(description = "Maximum number of times this coupon can be used", example = "100")
        Long maxUsages
) {}
