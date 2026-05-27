package com.example.coupon.model;

import com.neovisionaries.i18n.CountryCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

import static jakarta.persistence.EnumType.STRING;

@Entity
@Table(name = "coupons")
@Getter
@NoArgsConstructor
public class CouponEntity extends BaseEntity {

    @Column(name = "code", unique = true, nullable = false, length = 32)
    private String code;

    @Column(name = "current_usages", nullable = false)
    private Long currentUsages;

    @Column(name = "max_usages", nullable = false)
    private Long maxUsages;

    @Column(name = "country", nullable = false, length = 2)
    @Enumerated(STRING)
    private CountryCode country;

    @Column(name = "uuid", unique = true, nullable = false)
    private UUID uuid;

    public CouponEntity(String code, Long maxUsages, CountryCode country) {
        this.code = code;
        this.currentUsages = 0L;
        this.maxUsages = maxUsages;
        this.country = country;
        this.uuid = UUID.randomUUID();
    }

    public boolean isExhausted() {
        return currentUsages >= maxUsages;
    }

    public boolean isAvailableIn(CountryCode userCountry) {
        return country == userCountry;
    }

    public void incrementCurrentUsages() {
        this.currentUsages++;
    }
}
