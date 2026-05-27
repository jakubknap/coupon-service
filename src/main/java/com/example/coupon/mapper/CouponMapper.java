package com.example.coupon.mapper;

import com.example.coupon.dto.request.CreateCouponRequest;
import com.example.coupon.dto.response.CreateCouponResponse;
import com.example.coupon.model.CouponEntity;
import lombok.experimental.UtilityClass;

import java.util.Locale;

@UtilityClass
public class CouponMapper {

    public static String normalizeCode(String code) {
        return code.toUpperCase(Locale.ROOT);
    }

    public static CouponEntity fromCreateCouponRequestToEntity(CreateCouponRequest request) {
        return new CouponEntity(normalizeCode(request.code()),
                                request.maxUsages(),
                                request.country());
    }

    public static CreateCouponResponse toCreateCouponResponse(CouponEntity entity) {
        return new CreateCouponResponse(entity.getUuid(),
                                        entity.getCode(),
                                        entity.getMaxUsages(),
                                        entity.getCountry(),
                                        entity.getCreatedAt());
    }
}
