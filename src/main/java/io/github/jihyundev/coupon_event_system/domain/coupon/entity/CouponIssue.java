package io.github.jihyundev.coupon_event_system.domain.coupon.entity;

import io.github.jihyundev.coupon_event_system.domain.common.BaseTimeEntity;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponIssueStatus;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponPeriodType;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.DiscountType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
@Entity
@Table(name="tb_coupon_issue",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_tb_coupon_issue_request_id", columnNames = {"request_id"})
        })
public class CouponIssue extends BaseTimeEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coupon_pk", nullable = false, foreignKey = @ForeignKey(name="fk_tb_coupon_issue_coupon"))
    private Coupon coupon;

    @Column(name="member_id", nullable = false)
    private Long memberId;

    @Column(name="request_id", nullable = false, length = 36)
    private String requestId; //idempotency UUID

    @Column(name="issued_at", nullable = false)
    private Instant issuedAt;

    @Enumerated(EnumType.STRING)
    @Column(name="discount_type", nullable = false, length = 10)
    private DiscountType discountType;//할인타입(RATE, AMOUNT)

    @Column(name="discount_value", nullable = false)
    private BigDecimal discountValue; //할인율, 할인금액

    @Column(name="max_discount_amount")
    private BigDecimal maxDiscountAmount; //최대 할인 금액

    @Column(name="min_order_amount")
    private BigDecimal minOrderAmount; //최소 주문 금액

    @Enumerated(EnumType.STRING)
    @Column(name="use_period_type", nullable = false, length = 16)
    private CouponPeriodType usePeriodType; //쿠폰 사용 기간

    @Column(name="use_start_at")
    private Instant useStartAt; //사용 시작일

    @Column(name="use_end_at")
    private Instant useEndAt;//사용 종료일

    @Column(name="used_at")
    private Instant usedAt; //사용 시간

    @Enumerated(EnumType.STRING)
    @Column(name="status", nullable = false, length = 10)
    private CouponIssueStatus status;

    public void setCoupon(Coupon coupon) {
        this.coupon = coupon;
    }
}
