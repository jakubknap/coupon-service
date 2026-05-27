package com.example.coupon.controller.api;

import com.example.coupon.dto.request.CreateCouponRequest;
import com.example.coupon.dto.request.UseCouponRequest;
import com.example.coupon.dto.response.CreateCouponResponse;
import com.example.coupon.dto.response.UseCouponResponse;
import com.example.coupon.exception.dto.response.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;

public interface CouponApi {

    @Operation(summary = "Create a new coupon", description = "Creates a new discount coupon. Coupon codes are case-insensitive and stored in uppercase.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Coupon created", content = @Content(schema = @Schema(implementation = CreateCouponResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Coupon code already exists", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    ResponseEntity<CreateCouponResponse> createCoupon(@Valid @RequestBody CreateCouponRequest request);

    @Operation(summary = "Redeem a coupon", description = "Applies the coupon for the given user. The request's IP address is used to validate the coupon's country restriction.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coupon applied successfully", content = @Content(schema = @Schema(implementation = UseCouponResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Coupon not available in user's country", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Coupon not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Coupon already used by this user, or exhausted (max uses reached)", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "Geo-location service unavailable", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    ResponseEntity<UseCouponResponse> useCoupon(@Valid @RequestBody UseCouponRequest request, HttpServletRequest httpRequest);
}
