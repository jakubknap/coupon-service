package com.example.coupon.service;

import com.example.coupon.dto.request.CreateCouponRequest;
import com.example.coupon.dto.response.CreateCouponResponse;
import com.example.coupon.exception.domain.CouponException;
import com.example.coupon.mapper.CouponMapper;
import com.example.coupon.model.CouponEntity;
import com.example.coupon.repository.CouponRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.example.coupon.exception.response.code.CouponResponseCode.E01003;

@Slf4j
@Service
@RequiredArgsConstructor
public class CreateCouponService {

    private final CouponRepository couponRepository;

    @Transactional
    public CreateCouponResponse createCoupon(CreateCouponRequest request) {
        String normalizedCode = CouponMapper.normalizeCode(request.code());

        validateCouponDoesNotExist(normalizedCode);

        CouponEntity coupon = mapToCoupon(request);

        CouponEntity savedCoupon = saveCoupon(coupon);

        log.info("Created coupon: code={}, country={}, maxUsages={}", savedCoupon.getCode(), savedCoupon.getCountry(), savedCoupon.getMaxUsages());
        return CouponMapper.toCreateCouponResponse(savedCoupon);
    }

    private void validateCouponDoesNotExist(String code) {
        /*
         * Pre-check added intentionally for fast-fail validation and cleaner business flow.
         * Database constraint remains the final consistency guarantee for concurrent requests.
         */
        if (couponRepository.existsByCode(code)) {
            log.warn("Coupon already exists. Code: {}", code);
            throw new CouponException(E01003);
        }
    }

    private CouponEntity mapToCoupon(CreateCouponRequest request) {
        return CouponMapper.fromCreateCouponRequestToEntity(request);
    }

    private CouponEntity saveCoupon(CouponEntity coupon) {
        try {
            return couponRepository.saveAndFlush(coupon);
        } catch (DataIntegrityViolationException ex) {
            log.warn("Duplicate coupon creation attempt: code={}", coupon.getCode());
            throw new CouponException(E01003);
        }
    }
}
