package com.example.coupon.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

import static jakarta.persistence.FetchType.LAZY;
import static jakarta.persistence.GenerationType.IDENTITY;

@Entity
@Table(name = "coupon_usages",
       uniqueConstraints = @UniqueConstraint(
               name = "coupon_usages_coupon_user_unique",
               columnNames = {"coupon_id", "user_id"}
       )
)
@Getter
@NoArgsConstructor
public class CouponUsageEntity {

    @Id
    @GeneratedValue(strategy = IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = LAZY, optional = false)
    @JoinColumn(name = "coupon_id", nullable = false)
    private CouponEntity coupon;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "used_at", nullable = false)
    private Instant usedAt;

    public CouponUsageEntity(CouponEntity coupon, String userId) {
        this.coupon = coupon;
        this.userId = userId;
        this.usedAt = Instant.now();
    }
}
