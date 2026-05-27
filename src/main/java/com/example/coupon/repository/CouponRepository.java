package com.example.coupon.repository;

import com.example.coupon.model.CouponEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface CouponRepository extends JpaRepository<CouponEntity, Long> {

    boolean existsByCode(String code);

    Optional<CouponEntity> findByCode(String code);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE CouponEntity c
            SET c.currentUsages = c.currentUsages + 1
            WHERE c.code = :code
              AND c.currentUsages < c.maxUsages
            """)
    int incrementUsageIfAvailable(String code);
}
