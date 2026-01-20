package io.github.jihyundev.coupon_event_system.domain.coupon.service;

import io.github.jihyundev.coupon_event_system.domain.coupon.entity.Coupon;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponIssueCheckResult;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponPeriodType;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponStatus;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.DiscountType;
import io.github.jihyundev.coupon_event_system.domain.coupon.repository.CouponRepository;
import io.github.jihyundev.coupon_event_system.dto.request.CouponRegistRequestDto;
import io.github.jihyundev.coupon_event_system.dto.response.CouponDownloadResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CouponServiceTest {
    @MockitoBean
    private KafkaTemplate<String, Object> kafkaTemplate;

    @MockitoBean
    private StringRedisTemplate redis;

    @Autowired
    private CouponService couponService;

    @Autowired
    private CouponRepository couponRepository;

    @MockitoBean
    private CouponRedisService couponRedisService;


    @Test
    @DisplayName("쿠폰 저장시 redis 세팅 호출됨")
    void registerCoupon() {
        // given
        CouponRegistRequestDto couponDto = CouponRegistRequestDto.builder()
                .title("테스트 쿠폰")
                .issueTargetType("LIMIT")
                .issueLimitCount(100)
                .issueUnitCount(1)
                .discountType(DiscountType.AMOUNT)
                .discountValue(BigDecimal.valueOf(3000))
                .maxDiscountAmount(BigDecimal.valueOf(3000))
                .minOrderAmount(BigDecimal.valueOf(10000))
                .usePeriodType(CouponPeriodType.FIXED_PERIOD)
                .useStartAt(LocalDateTime.now())
                .useEndAt(LocalDateTime.now().plusDays(7))
                .validDays(null)
                .status(CouponStatus.ACTIVE)
                .build();

        // when
        Long saveId = couponService.save(couponDto);


        // then : DB 저장 검증
        assertThat(saveId).isNotNull();
        Coupon savedCoupon = couponRepository.findById(saveId).orElseThrow();
        assertThat(savedCoupon.getTitle()).isEqualTo("테스트 쿠폰");
        assertThat(savedCoupon.getStatus()).isEqualTo(CouponStatus.ACTIVE);
        assertThat(savedCoupon.getVersion()).isEqualTo(0L);

        // then : Redis 세팅 호출 검증 (coupon 객체 캡처)
        ArgumentCaptor<Coupon> couponCaptor = ArgumentCaptor.forClass(Coupon.class);
        verify(couponRedisService, times(1)).setCouponRedisScript(couponCaptor.capture());

        Coupon passedCoupon = couponCaptor.getValue();
        assertThat(passedCoupon.getId()).isEqualTo(saveId);
    }

    @Test
    @DisplayName("쿠폰 다운로드 요청 시 redis 검증 후 kafka send 호출됨")
    void couponDownload_shouldVerifyRedisAndKafkaCall_only() {
        // given
        String couponId = "C1";
        Long memberId = 1L;

        //Redis 정합성 체크 ok로 통과
        when(couponRedisService.tryIssue(eq(couponId), eq(memberId), anyString()))
                .thenReturn(CouponIssueCheckResult.OK);

        ValueOperations<String, String> valueOps = mock(ValueOperations.class); //redis 값 저장 담당 객체를 mock(가짜)로 하나 만듬
        when(redis.opsForValue()).thenReturn(valueOps); //redis.opsForValue()를 호출하면 위에 valueOps 객체를 돌려줌
        doNothing().when(valueOps).set(anyString(), anyString(), any(Duration.class)); //set()이 호출돼도 실제 동작은 안하고, 에러만 안나게 함.

        //kafka send 성공 future 반환
        @SuppressWarnings("unchecked")
        SendResult<String, Object> sendResult = (SendResult<String, Object>) mock(SendResult.class);
        CompletableFuture<SendResult<String, Object>> successFuture = CompletableFuture.completedFuture(sendResult);

        when(kafkaTemplate.send(eq("coupon.issue.requested"), eq(couponId), any(Object.class))).thenReturn(successFuture);

        // when
        CouponDownloadResponse res = couponService.requestDownload(couponId, memberId);

        // then 1) 비즈니스 결과 검증
        assertThat(res.result()).isEqualTo("ACCEPTED");
        assertThat(res.requestId()).isNotBlank();

        // then 2) Redis 정합성 체크 호출 여부
        verify(couponRedisService, times(1)).tryIssue(eq(couponId), eq(memberId), anyString());

        // then 3) Kafka send 호출 여부
        verify(kafkaTemplate, times(1)).send(eq("coupon.issue.requested"), eq(couponId), any(Object.class));
    }

}