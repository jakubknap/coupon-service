package com.example.coupon.service;

import com.example.coupon.dto.request.CreateCouponRequest;
import com.example.coupon.dto.request.UseCouponRequest;
import com.example.coupon.dto.response.CreateCouponResponse;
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
import static com.example.coupon.exception.response.code.CouponResponseCode.E01003;
import static com.example.coupon.exception.response.code.CouponResponseCode.E01004;

@Slf4j
@Service
@RequiredArgsConstructor
public class CouponService {

    private static final String COUPON_APPLIED_MESSAGE = "Coupon applied successfully";

    private final CouponRepository couponRepository;
    private final CouponUsageRepository couponUsageRepository;

    @Transactional
    public CreateCouponResponse createCoupon(CreateCouponRequest request) {
        String normalizedCode = CouponMapper.normalizeCode(request.code());

        /*
         * Pre-check added intentionally for fast-fail validation and cleaner business flow.
         * Database constraint remains the final consistency guarantee for concurrent requests.
         */
        if (couponRepository.existsByCode(normalizedCode)) {
            log.warn("Coupon already exists. Code: {}", normalizedCode);
            throw new CouponException(E01003);
        }

        CouponEntity coupon = CouponMapper.fromCreateCouponRequestToEntity(request);

        try {
            CouponEntity savedCoupon = couponRepository.saveAndFlush(coupon);
            log.info("Created coupon: code={}, country={}, maxUsages={}", savedCoupon.getCode(), savedCoupon.getCountry(), savedCoupon.getMaxUsages());
            return CouponMapper.toCreateCouponResponse(savedCoupon);
        } catch (DataIntegrityViolationException ex) {
            log.warn("Duplicate coupon creation attempt: code={}", normalizedCode);
            throw new CouponException(E01003);
        }
    }

    @Transactional(timeout = 5)
    public UseCouponResponse useCoupon(UseCouponRequest request, CountryCode userCountry) {
        String normalizedCode = CouponMapper.normalizeCode(request.code());
        String userId = request.userId();

        CouponEntity coupon = couponRepository.findByCode(normalizedCode)
                                              .orElseThrow(() -> {
                                                  log.warn("Coupon not found: code={}", normalizedCode);
                                                  return new CouponException(E01000);
                                              });

        if (!coupon.isAvailableIn(userCountry)) {
            log.warn("Coupon not available in country '{}', required: {}", userCountry, coupon.getCountry());
            throw new CouponException(E01004);
        }

        if (couponUsageRepository.existsByCouponAndUserId(coupon, userId)) {
            log.warn("Coupon already used: code={} userId={}", normalizedCode, userId);
            throw new CouponException(E01001);
        }

        int updated = couponRepository.incrementUsageIfAvailable(normalizedCode);
        if (updated == 0) {
            log.warn("Coupon exhausted: code={}", normalizedCode);
            throw new CouponException(E01002);
        }

        try {
            couponUsageRepository.saveAndFlush(new CouponUsageEntity(coupon, userId));
        } catch (DataIntegrityViolationException ex) {
            log.warn("Concurrent duplicate usage attempt: code={} userId={}", normalizedCode, userId);
            throw new CouponException(E01001);
        }

        log.info("Coupon '{}' used by '{}'", normalizedCode, userId);
        return new UseCouponResponse(normalizedCode, userId, COUPON_APPLIED_MESSAGE);
    }
}
