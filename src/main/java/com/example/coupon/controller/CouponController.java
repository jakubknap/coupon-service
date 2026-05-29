package com.example.coupon.controller;

import com.example.coupon.controller.api.CouponApi;
import com.example.coupon.dto.request.CreateCouponRequest;
import com.example.coupon.dto.request.UseCouponRequest;
import com.example.coupon.dto.response.CreateCouponResponse;
import com.example.coupon.dto.response.UseCouponResponse;
import com.example.coupon.geolocation.GeoLocationPort;
import com.example.coupon.service.CreateCouponService;
import com.example.coupon.service.UseCouponService;
import com.neovisionaries.i18n.CountryCode;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

import static com.example.coupon.util.IpUtil.extractClientIp;

@Slf4j
@RestController
@RequestMapping("/api/v1/coupons")
@RequiredArgsConstructor
@Tag(name = "Coupons", description = "Discount coupon management")
public class CouponController implements CouponApi {

    private final CreateCouponService createCouponService;
    private final GeoLocationPort geoLocationPort;
    private final UseCouponService useCouponService;

    @PostMapping
    public ResponseEntity<CreateCouponResponse> createCoupon(@Valid @RequestBody CreateCouponRequest request) {
        log.info("Creating coupon: code={}, country={}, maxUsages={}", request.code(), request.country(), request.maxUsages());
        CreateCouponResponse response = createCouponService.createCoupon(request);
        return ResponseEntity.created(URI.create("/api/v1/coupons/" + response.uuid()))
                             .body(response);
    }

    @PostMapping("/use")
    public ResponseEntity<UseCouponResponse> useCoupon(@Valid @RequestBody UseCouponRequest request, HttpServletRequest httpRequest) {
        log.info("Redeeming coupon: code={}, userId={}", request.code(), request.userId());
        String clientIp = extractClientIp(httpRequest);
        CountryCode userCountry = geoLocationPort.getCountryCode(clientIp);
        UseCouponResponse response = useCouponService.useCoupon(request, userCountry);
        return ResponseEntity.ok(response);
    }
}
