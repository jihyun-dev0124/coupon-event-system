package io.github.jihyundev.coupon_event_system.domain.coupon.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CouponIssueRequestEvent {
    private String eventId;
    private String eventType; //COUPON_ISSUE_REQUESTED
    private int schemaVersion;

    private String requestId;
    private String couponId;
    private Long couponPk;
    private Long memberId;

    private LocalDateTime occurredAt;
}
