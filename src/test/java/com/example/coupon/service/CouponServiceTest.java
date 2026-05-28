package com.example.coupon.service;

import com.example.coupon.dto.request.CreateCouponRequest;
import com.example.coupon.dto.request.UseCouponRequest;
import com.example.coupon.dto.response.CreateCouponResponse;
import com.example.coupon.dto.response.UseCouponResponse;
import com.example.coupon.exception.domain.CouponException;
import com.example.coupon.model.CouponEntity;
import com.example.coupon.model.CouponUsageEntity;
import com.example.coupon.repository.CouponRepository;
import com.example.coupon.repository.CouponUsageRepository;
import com.neovisionaries.i18n.CountryCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static com.example.coupon.exception.response.code.CouponResponseCode.E01000;
import static com.example.coupon.exception.response.code.CouponResponseCode.E01001;
import static com.example.coupon.exception.response.code.CouponResponseCode.E01002;
import static com.example.coupon.exception.response.code.CouponResponseCode.E01003;
import static com.example.coupon.exception.response.code.CouponResponseCode.E01004;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CouponServiceTest {

    private static final String COUPON_CODE = "WIOSNA";
    private static final String USER_ID = "user-1";
    private static final CountryCode COUNTRY_PL = CountryCode.PL;
    private static final long MAX_USAGES = 10L;

    @Mock
    private CouponRepository couponRepository;

    @Mock
    private CouponUsageRepository couponUsageRepository;

    @InjectMocks
    private CouponService couponService;

    private CouponEntity coupon;

    @BeforeEach
    void setUp() {
        coupon = new CouponEntity(COUPON_CODE, MAX_USAGES, COUNTRY_PL);
        ReflectionTestUtils.setField(coupon, "id", 1L);
    }

    @Test
    void createCoupon_validRequest_normalizesCodeAndPersists() {
        // given
        CreateCouponRequest request = new CreateCouponRequest("wiosna", COUNTRY_PL, MAX_USAGES);
        when(couponRepository.saveAndFlush(any(CouponEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        // when
        CreateCouponResponse response = couponService.createCoupon(request);

        // then
        assertThat(response.code()).isEqualTo(COUPON_CODE);
        assertThat(response.country()).isEqualTo(COUNTRY_PL);
        assertThat(response.maxUsages()).isEqualTo(MAX_USAGES);
        verify(couponRepository).saveAndFlush(any(CouponEntity.class));
    }

    @Test
    void createCoupon_duplicateCode_throwsCouponException() {
        // given
        CreateCouponRequest request = new CreateCouponRequest(COUPON_CODE, COUNTRY_PL, MAX_USAGES);
        when(couponRepository.existsByCode(COUPON_CODE)).thenReturn(true);

        // when / then
        assertThatThrownBy(() -> couponService.createCoupon(request))
                .isInstanceOf(CouponException.class)
                .extracting(ex -> ((CouponException) ex).getErrorCode())
                .isEqualTo(E01003);
    }

    @Test
    void useCoupon_validRequest_incrementsUsageAndReturnsResponse() {
        // given
        when(couponRepository.findByCode(COUPON_CODE)).thenReturn(Optional.of(coupon));
        when(couponUsageRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(couponRepository.incrementUsageIfAvailable(COUPON_CODE)).thenReturn(1);

        // when
        UseCouponResponse response = couponService.useCoupon(new UseCouponRequest(COUPON_CODE, USER_ID), COUNTRY_PL);

        // then
        assertThat(response.code()).isEqualTo(COUPON_CODE);
        assertThat(response.userId()).isEqualTo(USER_ID);
        verify(couponUsageRepository).saveAndFlush(any());
        verify(couponRepository).incrementUsageIfAvailable(COUPON_CODE);
    }

    @Test
    void useCoupon_lowercaseCode_normalizesBeforeLookup() {
        // given
        when(couponRepository.findByCode(COUPON_CODE)).thenReturn(Optional.of(coupon));
        when(couponUsageRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(couponRepository.incrementUsageIfAvailable(COUPON_CODE)).thenReturn(1);

        // when
        UseCouponResponse response = couponService.useCoupon(new UseCouponRequest("wiosna", USER_ID), COUNTRY_PL);

        // then
        assertThat(response.code()).isEqualTo(COUPON_CODE);
        verify(couponRepository).findByCode(COUPON_CODE);
    }

    @Test
    void useCoupon_couponNotFound_throwsCouponException() {
        // given
        when(couponRepository.findByCode(COUPON_CODE)).thenReturn(Optional.empty());

        // when / then
        assertThatThrownBy(() -> couponService.useCoupon(new UseCouponRequest(COUPON_CODE, USER_ID), COUNTRY_PL))
                .isInstanceOf(CouponException.class)
                .extracting(ex -> ((CouponException) ex).getErrorCode())
                .isEqualTo(E01000);
    }

    @Test
    void useCoupon_wrongCountry_throwsCouponException() {
        // given
        when(couponRepository.findByCode(COUPON_CODE)).thenReturn(Optional.of(coupon));

        // when / then
        assertThatThrownBy(() -> couponService.useCoupon(new UseCouponRequest(COUPON_CODE, USER_ID), CountryCode.DE))
                .isInstanceOf(CouponException.class)
                .extracting(ex -> ((CouponException) ex).getErrorCode())
                .isEqualTo(E01004);
    }

    @Test
    void useCoupon_exhausted_throwsCouponException() {
        // given
        ReflectionTestUtils.setField(coupon, "currentUsages", MAX_USAGES);
        when(couponRepository.findByCode(COUPON_CODE)).thenReturn(Optional.of(coupon));
        when(couponRepository.incrementUsageIfAvailable(COUPON_CODE)).thenReturn(0);

        // when / then
        assertThatThrownBy(() -> couponService.useCoupon(new UseCouponRequest(COUPON_CODE, USER_ID), COUNTRY_PL))
                .isInstanceOf(CouponException.class)
                .extracting(ex -> ((CouponException) ex).getErrorCode())
                .isEqualTo(E01002);
    }

    @Test
    void useCoupon_alreadyUsedByUser_throwsCouponException() {
        // given
        when(couponRepository.findByCode(COUPON_CODE)).thenReturn(Optional.of(coupon));
        when(couponUsageRepository.existsByCouponAndUserId(coupon, USER_ID)).thenReturn(true);

        // when / then
        assertThatThrownBy(() -> couponService.useCoupon(new UseCouponRequest(COUPON_CODE, USER_ID), COUNTRY_PL))
                .isInstanceOf(CouponException.class)
                .extracting(ex -> ((CouponException) ex).getErrorCode())
                .isEqualTo(E01001);

        verify(couponRepository).findByCode(COUPON_CODE);
        verify(couponRepository, never()).incrementUsageIfAvailable(any());
        verify(couponUsageRepository, never()).saveAndFlush(any());
    }

    @Test
    void useCoupon_alreadyUsedByUser_concurrentDuplicate_throwsCouponException() {
        // given
        when(couponRepository.findByCode(COUPON_CODE)).thenReturn(Optional.of(coupon));
        when(couponUsageRepository.existsByCouponAndUserId(coupon, USER_ID)).thenReturn(false);
        when(couponRepository.incrementUsageIfAvailable(COUPON_CODE)).thenReturn(1);
        when(couponUsageRepository.saveAndFlush(any(CouponUsageEntity.class))).thenThrow(DataIntegrityViolationException.class);

        // when / then
        assertThatThrownBy(() -> couponService.useCoupon(new UseCouponRequest(COUPON_CODE, USER_ID), COUNTRY_PL))
                .isInstanceOf(CouponException.class)
                .extracting(ex -> ((CouponException) ex).getErrorCode())
                .isEqualTo(E01001);

        verify(couponRepository).findByCode(COUPON_CODE);
        verify(couponRepository).incrementUsageIfAvailable(COUPON_CODE);
        verify(couponUsageRepository).saveAndFlush(any(CouponUsageEntity.class));
    }

    @Test
    void useCoupon_alreadyUsedAndExhausted_returnsAlreadyUsedNotExhausted() {
        // given — user already used the coupon and it's now exhausted
        // expected: E01001 (already used) takes priority over E01002 (exhausted)
        when(couponRepository.findByCode(COUPON_CODE)).thenReturn(Optional.of(coupon));
        when(couponUsageRepository.existsByCouponAndUserId(coupon, USER_ID)).thenReturn(true);

        // when / then
        assertThatThrownBy(() -> couponService.useCoupon(new UseCouponRequest(COUPON_CODE, USER_ID), COUNTRY_PL))
                .isInstanceOf(CouponException.class)
                .extracting(ex -> ((CouponException) ex).getErrorCode())
                .isEqualTo(E01001);

        verify(couponRepository, never()).incrementUsageIfAvailable(any());
    }
}
