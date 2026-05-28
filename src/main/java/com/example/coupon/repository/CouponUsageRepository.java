package com.example.coupon.repository;

import com.example.coupon.model.CouponEntity;
import com.example.coupon.model.CouponUsageEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CouponUsageRepository extends JpaRepository<CouponUsageEntity, Long> {

    boolean existsByCouponAndUserId(CouponEntity coupon, String userId);
}
