package io.github.jihyundev.coupon_event_system.domain.coupon.consumer;

import io.github.jihyundev.coupon_event_system.domain.coupon.entity.Coupon;
import io.github.jihyundev.coupon_event_system.domain.coupon.entity.CouponIssue;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponIssueStatus;
import io.github.jihyundev.coupon_event_system.domain.coupon.event.CouponIssueRequestEvent;
import io.github.jihyundev.coupon_event_system.domain.coupon.repository.CouponIssueRepository;
import io.github.jihyundev.coupon_event_system.domain.coupon.repository.CouponRepository;
import io.github.jihyundev.coupon_event_system.domain.coupon.service.CouponRedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class CouponIssueHandler {
    private final CouponRepository couponRepository;
    private final CouponIssueRepository couponIssueRepository;
    private final CouponRedisService couponRedisService; //CONFIRMED 업데이트, pending 삭제 등
    private final Clock clock = Clock.systemDefaultZone();

    @Transactional
    public void handle(CouponIssueRequestEvent event) {
        //1) 멱등 : requestId로 먼저 존재 확인
        //트래픽이 크면 exists 쿼리 한번 더 생기므로 보통은 insert 시도 후 중복 예외 처리만 해도 충분
        try {
            Coupon coupon = findByCouponId(event.getCouponId());
            CouponIssue issue = CouponIssue.builder()
                    .coupon(coupon)
                    .memberId(event.getMemberId())
                    .requestId(event.getRequestId())
                    .issuedAt(Instant.now(clock))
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
            coupon.incrementIssueCount(); //발급 수 증가

            //Redis 상태 확정
            couponRedisService.setStatusComfirmed(event.getCouponId(), event.getMemberId());
            //Redis pending 삭제
            couponRedisService.deletePending(event.getRequestId());

        } catch (DataIntegrityViolationException e) {
            //중복 이벤트/재처리 : 이미 발급된 것으로 간주하고 "정상 처리"
            log.info("Idemponent duplicate. requestId={}, couponId={}, memberId={}", event.getRequestId(), event.getCouponId(), event.getMemberId());

            //Redis가 아직 reserved일 수 있으니 확정
            couponRedisService.setStatusComfirmed(event.getCouponId(), event.getMemberId());
        }

    }

    @Cacheable(value = "coupon", key="#publicCouponId")
    public Coupon findByCouponId(String publicCouponId) {
        return couponRepository.findByCouponId(publicCouponId)
                .orElseThrow(() -> new IllegalArgumentException("Coupon Not found. public couponId="+publicCouponId));
    }

}
