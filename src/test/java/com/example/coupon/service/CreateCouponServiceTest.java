package com.example.coupon.service;

import com.example.coupon.dto.request.CreateCouponRequest;
import com.example.coupon.dto.response.CreateCouponResponse;
import com.example.coupon.exception.domain.CouponException;
import com.example.coupon.model.CouponEntity;
import com.example.coupon.repository.CouponRepository;
import com.neovisionaries.i18n.CountryCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.example.coupon.exception.response.code.CouponResponseCode.E01003;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateCouponServiceTest {

    private static final String COUPON_CODE = "WIOSNA";
    private static final CountryCode COUNTRY_PL = CountryCode.PL;
    private static final long MAX_USAGES = 10L;

    @Mock
    private CouponRepository couponRepository;

    @InjectMocks
    private CreateCouponService createCouponService;

    @Test
    void createCoupon_validRequest_normalizesCodeAndPersists() {
        // given
        CreateCouponRequest request = new CreateCouponRequest("wiosna", COUNTRY_PL, MAX_USAGES);
        when(couponRepository.saveAndFlush(any(CouponEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        // when
        CreateCouponResponse response = createCouponService.createCoupon(request);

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
        assertThatThrownBy(() -> createCouponService.createCoupon(request))
                .isInstanceOf(CouponException.class)
                .extracting(ex -> ((CouponException) ex).getErrorCode())
                .isEqualTo(E01003);
    }
}
