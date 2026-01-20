package io.github.jihyundev.coupon_event_system.domain.coupon.service;

import io.github.jihyundev.coupon_event_system.common.KafkaPartitionKey;
import io.github.jihyundev.coupon_event_system.domain.coupon.entity.Coupon;
import io.github.jihyundev.coupon_event_system.domain.coupon.entity.CouponIssue;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponIssueCheckResult;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponIssueStatus;
import io.github.jihyundev.coupon_event_system.domain.coupon.repository.CouponIssueRepository;
import io.github.jihyundev.coupon_event_system.domain.coupon.repository.CouponRepository;
import io.github.jihyundev.coupon_event_system.dto.request.CouponRegistRequestDto;
import io.github.jihyundev.coupon_event_system.dto.request.CouponSearchCondition;
import io.github.jihyundev.coupon_event_system.dto.response.CouponDownloadResponse;
import io.github.jihyundev.coupon_event_system.dto.response.CouponListRow;
import io.github.jihyundev.coupon_event_system.domain.coupon.event.CouponIssueRequestEvent;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CouponService {
    private final StringRedisTemplate redis;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final CouponRedisService couponRedisService;
    private final CouponRepository couponRepository;
    private final CouponIssueRepository couponIssueRepository;

    @Transactional
    public Long save(CouponRegistRequestDto couponDto) {
        Coupon coupon = couponDto.toEntity();
        Long id = couponRepository.save(coupon).getId();
        couponRedisService.setCouponRedisScript(coupon);
        return id;
    }

    public Page<CouponListRow> search(CouponSearchCondition cond, Pageable pageable) {
        return couponRepository.search(cond, pageable);
    }

    /**
     * 쿠폰 다운로드
     * @param couponId
     * @param memberId
     * @return
     */
    public CouponDownloadResponse requestDownload(String couponId, Long memberId) {
        String requestId = UUID.randomUUID().toString();
        CouponIssueCheckResult check;
        try {
            check = couponRedisService.tryIssue(couponId, memberId, requestId);
        } catch (RedisIssueException e) {
            return CouponDownloadResponse.failed(e.getCode(), "요청 처리 중 오류가 발생했습니다.");
        }

        switch (check) {
            case NOT_REGISTERED:
            case CLOSED:
            case NOT_OPEN_YET:
                return CouponDownloadResponse.expired();
            case ALREADY_ISSUED:
                return CouponDownloadResponse.alreadyExpired();
            case SOLD_OUT:
                return CouponDownloadResponse.soldout();
            case OK:
                break;
        }

        //OK -> pending set
        couponRedisService.setPending(requestId, couponId, memberId);

        CouponIssueRequestEvent event = CouponIssueRequestEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("COUPON_ISSUE_REQUESTED")
                .schemaVersion(1)
                .requestId(requestId)
                .couponId(couponId)
                .memberId(memberId)
                .occurredAt(LocalDateTime.now())
                .build();

        try {
            kafkaTemplate.send("coupon.issue.requested", couponId, event);
        } catch (Exception e) {
            log.error("Kafka send failed immediately. requestId={}", requestId, e);
            return CouponDownloadResponse.failed("KAFKA_ERROR", "요청이 접수되었으나 처리 지연이 발생했습니다.");
        }

        return CouponDownloadResponse.accepted(requestId);
    }

    @Transactional
    public CouponDownloadResponse requestDownloadRdb(String couponId, @NotNull Long memberId) {
        Coupon coupon = couponRepository.findByCouponId(couponId).orElse(null);
        if(coupon == null) return CouponDownloadResponse.failed("FAILED", "쿠폰 정보를 찾을 수 없습니다.");


        int updated = couponRepository.decreaseRemainCount(coupon.getId());
        if (updated == 0) {
            return CouponDownloadResponse.soldout();
        }

        try {
            String requestId = UUID.randomUUID().toString();
            CouponIssue issue = CouponIssue.builder()
                    .coupon(coupon)
                    .memberId(memberId)
                    .requestId(requestId)
                    .issuedAt(Instant.now())
                    .discountType(coupon.getDiscountType())
                    .discountValue(coupon.getDiscountValue())
                    .maxDiscountAmount(coupon.getMaxDiscountAmount())
                    .minOrderAmount(coupon.getMinOrderAmount())
                    .usePeriodType(coupon.getUsePeriodType())
                    .useStartAt(coupon.getUseStartAt())
                    .useEndAt(coupon.getUseEndAt())
                    .status(CouponIssueStatus.ISSUED)
                    .build();

            couponIssueRepository.save(issue);
            return CouponDownloadResponse.accepted(requestId);
        } catch (DataIntegrityViolationException e) {
            return CouponDownloadResponse.alreadyExpired();
        }
    }
}
