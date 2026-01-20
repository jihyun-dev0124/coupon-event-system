package io.github.jihyundev.coupon_event_system;

import io.github.jihyundev.coupon_event_system.domain.coupon.entity.Coupon;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponIssueCheckResult;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponPeriodType;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponStatus;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.DiscountType;
import io.github.jihyundev.coupon_event_system.domain.coupon.repository.CouponIssueRepository;
import io.github.jihyundev.coupon_event_system.domain.coupon.repository.CouponRepository;
import io.github.jihyundev.coupon_event_system.domain.coupon.service.CouponRedisService;
import io.github.jihyundev.coupon_event_system.domain.coupon.service.CouponService;
import io.github.jihyundev.coupon_event_system.dto.request.CouponRegistRequestDto;
import io.github.jihyundev.coupon_event_system.dto.response.CouponDownloadResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.*;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
@EmbeddedKafka(
        partitions = 1,
        topics = {"coupon.issue.requested", "coupon.issue.requested.DLT"}
)
class CouponDownloadIntegrationTest {

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.redis.host", redis::getHost);
        registry.add("spring.redis.port", () -> redis.getMappedPort(6379));

        // EmbeddedKafka는 spring-kafka-test가 자동으로 spring.kafka.bootstrap-servers를 주입합니다.
        // 만약 환경에 따라 안 되면, 아래처럼 직접 등록해야 합니다:
        // registry.add("spring.kafka.bootstrap-servers", () -> System.getProperty("spring.embedded.kafka.brokers"));
    }

    @Autowired CouponService couponService;
    @Autowired StringRedisTemplate redisTemplate;
    @Autowired CouponIssueRepository couponIssueRepository;
    @Autowired CouponRepository couponRepository;

    @MockitoSpyBean
    CouponRedisService couponRedisService;

    @BeforeEach
    void clean() {
        redisTemplate.getConnectionFactory().getConnection().serverCommands().flushDb();
    }

    @Test
    @DisplayName("다운로드시 컨슈머는 db에 저장하고 redis pending 삭제")
    void download_ok_then_consumer_persists_db_and_deletes_pending() {
        // given
        Long memberId = 1L;
        Coupon coupon = new Coupon("테스트 쿠폰", "LIMIT", 100, 1,
                DiscountType.AMOUNT, BigDecimal.valueOf(3000), BigDecimal.valueOf(3000), BigDecimal.valueOf(10000),
                CouponPeriodType.FIXED_PERIOD, Instant.now(), Instant.now().plus(Duration.ofDays(7)), null, CouponStatus.ACTIVE);
        couponRepository.save(coupon);
        couponRedisService.setCouponRedisScript(coupon);
        String couponId = coupon.getCouponId();


        //Redis 판정 결과 성공으로 고정
        willAnswer(invocation -> {
            return CouponIssueCheckResult.OK;
        }).given(couponRedisService).tryIssue(eq(couponId), eq(memberId), anyString());

        // when
        CouponDownloadResponse resp = couponService.requestDownload(couponId, memberId);

        // then: API는 accepted를 반환
        assertThat(resp).isNotNull();
        assertThat(resp.httpStatus()).isEqualTo(HttpStatus.ACCEPTED.value());

        String requestId = resp.requestId();
        assertThat(requestId).isNotBlank();

        //then: pending이 먼저 잡혀야 함(producer 보정)
        String pendingKey = "coupon:pending:" + requestId;
        assertThat(redisTemplate.opsForValue().get(pendingKey)).isNotNull();

        //then: Cousumer가 DB insert + pending 삭제까지 완료될 때까지 대기
        Awaitility.await()
                .atMost(30, TimeUnit.SECONDS)
                .pollInterval(Duration.ofMillis(200))
                .untilAsserted(() -> {
                    //db 반영 확인
                    assertThat(couponIssueRepository.existsByRequestId(requestId)).isTrue();
                    //pending 삭제 확인
                    assertThat(redisTemplate.opsForValue().get(pendingKey)).isNull();
                });
    }

    @Test
    @DisplayName("이미 발행된 쿠폰은 pending 호출하지 않고, db 반영도 없음")
    void download_alreadyIssued_returns_conflict_and_no_kafka_side_effect() {
        //given
        Long memberId = 1L;
        Coupon coupon = new Coupon("테스트 쿠폰", "LIMIT", 100, 1,
                DiscountType.AMOUNT, BigDecimal.valueOf(3000), BigDecimal.valueOf(3000), BigDecimal.valueOf(10000),
                CouponPeriodType.FIXED_PERIOD, Instant.now(), Instant.now().plus(Duration.ofDays(7)), null, CouponStatus.ACTIVE);
        couponRepository.save(coupon);
        couponRedisService.setCouponRedisScript(coupon);
        String couponId = coupon.getCouponId();

        willReturn(CouponIssueCheckResult.ALREADY_ISSUED)
                .given(couponRedisService).tryIssue(eq(couponId), eq(memberId), anyString());

        // when
        CouponDownloadResponse resp = couponService.requestDownload(couponId, memberId);

        // then
        assertThat(resp.httpStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(redisTemplate.keys("coupon:pending:*")).isEmpty();
        assertThat(couponIssueRepository.count()).isEqualTo(0);
    }

    @Test
    @DisplayName("재고소진된 구폰")
    void download_soldOut_returns_soldout_and_no_db_write() {
        // given
        Long memberId = 1L;
        Coupon coupon = new Coupon("테스트 쿠폰", "LIMIT", 100, 1,
                DiscountType.AMOUNT, BigDecimal.valueOf(3000), BigDecimal.valueOf(3000), BigDecimal.valueOf(10000),
                CouponPeriodType.FIXED_PERIOD, Instant.now(), Instant.now().plus(Duration.ofDays(7)), null, CouponStatus.ACTIVE);
        couponRepository.save(coupon);
        couponRedisService.setCouponRedisScript(coupon);
        String couponId = coupon.getCouponId();

        willReturn(CouponIssueCheckResult.SOLD_OUT)
                .given(couponRedisService).tryIssue(eq(couponId), eq(memberId), anyString());

        // when
        CouponDownloadResponse resp = couponService.requestDownload(couponId, memberId);

        // then
        assertThat(resp.httpStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(redisTemplate.keys("coupon:pending:*")).isEmpty();
        assertThat(couponIssueRepository.count()).isEqualTo(0);
    }


}
