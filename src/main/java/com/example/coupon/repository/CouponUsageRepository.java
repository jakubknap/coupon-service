package com.example.coupon.repository;

import com.example.coupon.model.CouponUsageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CouponUsageRepository extends JpaRepository<CouponUsageEntity, Long> {

    @Query(value = """
            SELECT EXISTS(SELECT 1
                          FROM coupon_usages cu
                                   JOIN coupons c ON c.id = cu.coupon_id
                          WHERE c.code = :code
                            AND cu.user_id = :userId)
            
            """, nativeQuery = true)
    boolean existsByCouponCodeAndUserId(String code, String userId);
}
