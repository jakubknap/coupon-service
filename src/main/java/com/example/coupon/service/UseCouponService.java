package com.example.coupon.service;

import com.example.coupon.dto.request.UseCouponRequest;
import com.example.coupon.dto.response.UseCouponResponse;
import com.example.coupon.exception.domain.CouponException;
import com.example.coupon.mapper.CouponMapper;
import com.example.coupon.model.CouponEntity;
import com.example.coupon.model.CouponUsageEntity;
import com.example.coupon.repository.CouponRepository;
import com.example.coupon.repository.CouponUsageRepository;
import com.neovisionaries.i18n.CountryCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.example.coupon.exception.response.code.CouponResponseCode.E01000;
import static com.example.coupon.exception.response.code.CouponResponseCode.E01001;
import static com.example.coupon.exception.response.code.CouponResponseCode.E01002;
import static com.example.coupon.exception.response.code.CouponResponseCode.E01004;

@Slf4j
@Service
@RequiredArgsConstructor
public class UseCouponService {

    private static final String COUPON_APPLIED_MESSAGE = "Coupon applied successfully";

    private final CouponRepository couponRepository;
    private final CouponUsageRepository couponUsageRepository;

    @Transactional
    public UseCouponResponse useCoupon(UseCouponRequest request, CountryCode userCountry) {

        String normalizedCode = CouponMapper.normalizeCode(request.code());

        CouponEntity coupon = getCoupon(normalizedCode);

        validateCountry(coupon, userCountry);

        validateCouponNotUsed(coupon, request.userId());

        incrementCouponUsage(normalizedCode);

        saveCouponUsage(coupon, request.userId());

        log.info("Coupon '{}' used by '{}'", normalizedCode, request.userId());
        return new UseCouponResponse(normalizedCode, request.userId(), COUPON_APPLIED_MESSAGE);
    }

    private CouponEntity getCoupon(String code) {
        return couponRepository.findByCode(code)
                               .orElseThrow(() -> {
                                   log.warn("Coupon not found: code={}", code);
                                   return new CouponException(E01000);
                               });
    }

    private void validateCountry(CouponEntity coupon, CountryCode userCountry) {
        if (!coupon.isAvailableIn(userCountry)) {
            log.warn("Coupon not available in country '{}', required: {}", userCountry, coupon.getCountry());
            throw new CouponException(E01004);
        }
    }

    private void validateCouponNotUsed(CouponEntity coupon, String userId) {
        if (couponUsageRepository.existsByCouponAndUserId(coupon, userId)) {
            log.warn("Coupon already used: code={} userId={}", coupon.getCode(), userId);
            throw new CouponException(E01001);
        }
    }

    private void incrementCouponUsage(String code) {
        int updated = couponRepository.incrementUsageIfAvailable(code);

        if (updated == 0) {
            log.warn("Coupon exhausted: code={}", code);
            throw new CouponException(E01002);
        }
    }

    private void saveCouponUsage(CouponEntity coupon, String userId) {
        try {
            couponUsageRepository.saveAndFlush(new CouponUsageEntity(coupon, userId));
        } catch (DataIntegrityViolationException ex) {
            log.warn("Concurrent duplicate usage attempt: code={} userId={}", coupon.getCode(), userId);
            throw new CouponException(E01001);
        }
    }
}
