package com.example.coupon.controller;

import com.example.coupon.dto.ErrorResponseTestDto;
import com.example.coupon.dto.request.CreateCouponRequest;
import com.example.coupon.dto.request.UseCouponRequest;
import com.example.coupon.dto.response.CreateCouponResponse;
import com.example.coupon.dto.response.UseCouponResponse;
import com.example.coupon.exception.dto.FieldError;
import com.example.coupon.geolocation.GeoLocationPort;
import com.example.coupon.repository.CouponRepository;
import com.example.coupon.repository.CouponUsageRepository;
import com.neovisionaries.i18n.CountryCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.ExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static com.example.coupon.exception.response.code.CouponResponseCode.E01000;
import static com.example.coupon.exception.response.code.CouponResponseCode.E01001;
import static com.example.coupon.exception.response.code.CouponResponseCode.E01002;
import static com.example.coupon.exception.response.code.CouponResponseCode.E01003;
import static com.example.coupon.exception.response.code.CouponResponseCode.E01004;
import static com.example.coupon.exception.response.code.GlobalResponseCode.E00000;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@AutoConfigureRestTestClient
class CouponControllerIntegrationTest {

    private static final String COUPONS_URI = "/api/v1/coupons";
    private static final String COUPONS_USE_URI = COUPONS_URI + "/use";

    private static final String USER_ID = "user-1";
    private static final String COUPON_CODE = "WIOSNA2026";
    private static final long MAX_USAGES = 10L;
    private static final CountryCode COUNTRY_PL = CountryCode.PL;

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine")
            .withDatabaseName("coupon_db")
            .withUsername("coupon_user")
            .withPassword("coupon_password");

    @Container
    @SuppressWarnings("resource")
    static GenericContainer<?> redis = new GenericContainer<>("redis:8-alpine")
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }

    @MockitoBean
    private GeoLocationPort geoLocationPort;

    @Autowired
    private RestTestClient restTestClient;

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private CouponUsageRepository couponUsageRepository;

    @BeforeEach
    void cleanUp() {
        couponUsageRepository.deleteAll();
        couponRepository.deleteAll();
    }

    @Test
    void createCoupon_validRequest_returns201() {
        // given
        CreateCouponRequest request = createRequest(COUPON_CODE, MAX_USAGES, COUNTRY_PL);

        // when
        CreateCouponResponse response = restTestClient.post()
                                                      .uri(COUPONS_URI)
                                                      .body(request)
                                                      .exchange()
                                                      .expectStatus().isCreated()
                                                      .expectBody(CreateCouponResponse.class)
                                                      .returnResult()
                                                      .getResponseBody();

        // then
        assertThat(response).isNotNull();
        assertThat(response.code()).isEqualTo(COUPON_CODE);
        assertThat(response.maxUsages()).isEqualTo(MAX_USAGES);
        assertThat(response.country()).isEqualTo(COUNTRY_PL);
    }

    @Test
    void createCoupon_codeIsCaseInsensitive_storedUpperCase() {
        // when
        CreateCouponResponse response = restTestClient.post()
                                                      .uri(COUPONS_URI)
                                                      .body(createRequest("wiosna", 10L, COUNTRY_PL))
                                                      .exchange()
                                                      .expectStatus().isCreated()
                                                      .expectBody(CreateCouponResponse.class)
                                                      .returnResult()
                                                      .getResponseBody();

        // then
        assertThat(response).isNotNull();
        assertThat(response.code()).isEqualTo("WIOSNA");
    }

    @Test
    void createCoupon_duplicateCode_returns409() {
        // given
        createCoupon(COUPON_CODE, MAX_USAGES);
        ErrorResponseTestDto expectedErrorResponse = ErrorResponseTestDto.of(E01003);

        // when / then
        restTestClient.post()
                      .uri(COUPONS_URI)
                      .body(createRequest(COUPON_CODE, MAX_USAGES, COUNTRY_PL))
                      .exchange()
                      .expectStatus().is4xxClientError()
                      .expectBody(ErrorResponseTestDto.class).isEqualTo(expectedErrorResponse);
    }

    @Test
    void createCoupon_missingCode_returns400() {
        // given
        ErrorResponseTestDto expectedErrorResponse = ErrorResponseTestDto.of(E00000, Set.of(new FieldError("code", "must not be blank")));

        // when / then
        restTestClient.post()
                      .uri(COUPONS_URI)
                      .body(createRequest(null, MAX_USAGES, COUNTRY_PL))
                      .exchange()
                      .expectStatus().is4xxClientError()
                      .expectBody(ErrorResponseTestDto.class).isEqualTo(expectedErrorResponse);
    }

    @Test
    void createCoupon_undefinedCountry_returns400() {
        // given — CountryCode.UNDEFINED is a valid enum value but not a real country
        ErrorResponseTestDto expectedErrorResponse = ErrorResponseTestDto.of(E00000, Set.of(new FieldError("country", "must be a valid ISO 3166-1 alpha-2 country code")));

        // when / then
        restTestClient.post()
                      .uri(COUPONS_URI)
                      .body(createRequest(COUPON_CODE, MAX_USAGES, CountryCode.UNDEFINED))
                      .exchange()
                      .expectStatus().isBadRequest()
                      .expectBody(ErrorResponseTestDto.class).isEqualTo(expectedErrorResponse);
    }

    @Test
    void useCoupon_validRequest_returns200() {
        // given
        createCoupon(COUPON_CODE, MAX_USAGES);
        when(geoLocationPort.getCountryCode(anyString())).thenReturn(COUNTRY_PL);

        // when
        UseCouponResponse response = restTestClient.post()
                                                   .uri(COUPONS_USE_URI)
                                                   .body(useRequest(COUPON_CODE, USER_ID))
                                                   .exchange()
                                                   .expectStatus().isOk()
                                                   .expectBody(UseCouponResponse.class)
                                                   .returnResult()
                                                   .getResponseBody();

        // then
        assertThat(response).isNotNull();
        assertThat(response.code()).isEqualTo(COUPON_CODE);
        assertThat(response.userId()).isEqualTo(USER_ID);
    }

    @Test
    void useCoupon_couponNotFound_returns404() {
        // given
        when(geoLocationPort.getCountryCode(anyString())).thenReturn(COUNTRY_PL);
        ErrorResponseTestDto expectedErrorResponse = ErrorResponseTestDto.of(E01000);

        // when / then
        restTestClient.post()
                      .uri(COUPONS_USE_URI)
                      .body(useRequest("MISSING", USER_ID))
                      .exchange()
                      .expectStatus().is4xxClientError()
                      .expectBody(ErrorResponseTestDto.class).isEqualTo(expectedErrorResponse);
    }

    @Test
    void useCoupon_wrongCountry_returns403() {
        // given
        String couponCode = "PL_ONLY";
        createCoupon(couponCode, MAX_USAGES);
        when(geoLocationPort.getCountryCode(anyString())).thenReturn(CountryCode.DE);
        ErrorResponseTestDto expectedErrorResponse = ErrorResponseTestDto.of(E01004);

        // when / then
        restTestClient.post()
                      .uri(COUPONS_USE_URI)
                      .body(useRequest(couponCode, USER_ID))
                      .exchange()
                      .expectStatus().is4xxClientError()
                      .expectBody(ErrorResponseTestDto.class).isEqualTo(expectedErrorResponse);
    }

    @Test
    void useCoupon_alreadyUsedBySameUser_returns422() {
        // given
        createCoupon(COUPON_CODE, MAX_USAGES);
        when(geoLocationPort.getCountryCode(anyString())).thenReturn(COUNTRY_PL);
        ErrorResponseTestDto expectedErrorResponse = ErrorResponseTestDto.of(E01001);

        restTestClient.post()
                      .uri(COUPONS_USE_URI)
                      .body(useRequest(COUPON_CODE, USER_ID))
                      .exchange()
                      .expectStatus().isOk();

        // when / then
        restTestClient.post()
                      .uri(COUPONS_USE_URI)
                      .body(useRequest(COUPON_CODE, USER_ID))
                      .exchange()
                      .expectStatus().is4xxClientError()
                      .expectBody(ErrorResponseTestDto.class).isEqualTo(expectedErrorResponse);
    }

    @Test
    void useCoupon_exhausted_returns422() {
        // given
        createCoupon(COUPON_CODE, 2L);
        when(geoLocationPort.getCountryCode(anyString())).thenReturn(COUNTRY_PL);

        restTestClient.post()
                      .uri(COUPONS_USE_URI)
                      .body(useRequest(COUPON_CODE, "user-A"))
                      .exchange()
                      .expectStatus().isOk();

        restTestClient.post()
                      .uri(COUPONS_USE_URI)
                      .body(useRequest(COUPON_CODE, "user-B"))
                      .exchange()
                      .expectStatus().isOk();

        ErrorResponseTestDto expectedErrorResponse = ErrorResponseTestDto.of(E01002);

        // when / then
        restTestClient.post()
                      .uri(COUPONS_USE_URI)
                      .body(useRequest(COUPON_CODE, "user-C"))
                      .exchange()
                      .expectStatus().is4xxClientError()
                      .expectBody(ErrorResponseTestDto.class).isEqualTo(expectedErrorResponse);
    }

    @Test
    void useCoupon_differentUsersSameCoupon_allSucceedWithinLimit() {
        // given
        long limit = 5L;
        createCoupon(COUPON_CODE, limit);
        when(geoLocationPort.getCountryCode(anyString())).thenReturn(COUNTRY_PL);
        ErrorResponseTestDto expectedErrorResponse = ErrorResponseTestDto.of(E01002);

        // when
        for (int i = 1; i <= limit; i++) {
            restTestClient.post()
                          .uri(COUPONS_USE_URI)
                          .body(useRequest(COUPON_CODE, "user-" + i))
                          .exchange()
                          .expectStatus().isOk();
        }

        // then — next user gets exhausted error
        restTestClient.post()
                      .uri(COUPONS_USE_URI)
                      .body(useRequest(COUPON_CODE, "user-over-limit"))
                      .exchange()
                      .expectStatus().is4xxClientError()
                      .expectBody(ErrorResponseTestDto.class).isEqualTo(expectedErrorResponse);
    }

    /**
     * Concurrency test: fires N threads simultaneously against a coupon with maxUses=5.
     * Verifies that exactly 5 succeed and no over-redemption occurs.
     */
    @Test
    void useCoupon_concurrentRequests_respectMaxUses() throws InterruptedException {
        // given
        long maxUses = 5L;
        int threadCount = 20;
        createCoupon(COUPON_CODE, maxUses);
        when(geoLocationPort.getCountryCode(anyString())).thenReturn(COUNTRY_PL);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger exhaustedCount = new AtomicInteger();
        List<Throwable> unexpected = new CopyOnWriteArrayList<>();

        // when
        for (int i = 0; i < threadCount; i++) {
            final String userId = "concurrent-user-" + i;
            executor.submit(() -> {
                try {
                    startGate.await();
                    ExchangeResult result = restTestClient.post()
                                                          .uri(COUPONS_USE_URI)
                                                          .body(useRequest(COUPON_CODE, userId))
                                                          .exchange()
                                                          .returnResult();
                    if (result.getStatus() == HttpStatus.OK) {
                        successCount.incrementAndGet();
                    } else if (result.getStatus() == HttpStatus.UNPROCESSABLE_CONTENT) {
                        exhaustedCount.incrementAndGet();
                    }
                } catch (Exception ex) {
                    unexpected.add(ex);
                } finally {
                    done.countDown();
                }
            });
        }

        startGate.countDown();

        // then
        assertThat(done.await(30, TimeUnit.SECONDS)).isTrue();
        executor.shutdown();
        assertThat(unexpected).isEmpty();
        assertThat(successCount.get()).isEqualTo(maxUses);
        assertThat(exhaustedCount.get()).isEqualTo(threadCount - maxUses);
    }

    private void createCoupon(String code, long maxUsages) {
        restTestClient.post()
                      .uri(COUPONS_URI)
                      .body(createRequest(code, maxUsages, CouponControllerIntegrationTest.COUNTRY_PL))
                      .exchange()
                      .expectStatus().isCreated();
    }

    private CreateCouponRequest createRequest(String code, Long maxUsages, CountryCode country) {
        return new CreateCouponRequest(code, country, maxUsages);
    }

    private UseCouponRequest useRequest(String code, String userId) {
        return new UseCouponRequest(code, userId);
    }
}
