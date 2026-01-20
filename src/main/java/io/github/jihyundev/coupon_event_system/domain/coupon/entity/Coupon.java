package io.github.jihyundev.coupon_event_system.domain.coupon.entity;

import io.github.jihyundev.coupon_event_system.domain.common.BaseTimeEntity;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponPeriodType;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponStatus;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.DiscountType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "tb_coupon", uniqueConstraints = @UniqueConstraint(name="uk_tb_coupon_coupon_id", columnNames = {"coupon_id"}))
public class Coupon extends BaseTimeEntity {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "coupon_id", nullable = false, length = 36, updatable=false)
    private String couponId;

    @Column(name = "title", nullable = false, length = 100)
    private String title;

    @Column(name = "issue_target_type", nullable = false, length = 10)
    private String issueTargetType; //LIMIT, UNLIMIT

    @Column(name = "issue_limit_count")
    private Integer issueLimitCount;

    @Column(name = "issue_unit_count", nullable = false)
    private int issueUnitCount;

    @Enumerated(EnumType.STRING)
    @Column(name="discount_type", nullable = false, length = 10)
    private DiscountType discountType;//할인타입(RATE, AMOUNT)

    @Column(name = "discount_value", nullable = false)
    private BigDecimal discountValue;

    @Column(name = "max_discount_amount")
    private BigDecimal maxDiscountAmount;

    @Column(name = "min_order_amount")
    private BigDecimal minOrderAmount;

    @Enumerated(EnumType.STRING)
    @Column(name ="use_period_type", nullable = false, length = 16)
    private CouponPeriodType usePeriodType; //쿠폰 사용 기간 타입

    @Column(name = "use_start_at")
    private Instant useStartAt;

    @Column(name = "use_end_at")
    private Instant useEndAt;

    @Column(name = "valid_days")
    private Integer validDays; //발급 후 N일

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CouponStatus status;

    @Version
    @Column(name = "version")
    private Long version;

    @Column(name ="issued_count")
    private int issuedCount; //발급된 쿠폰 수

    @Column(name="remain_count")
    private int remainCount; //rdb 쿠폰 테스트 용(차감)

    @OneToMany(mappedBy = "coupon")
    private List<CouponIssue> issues = new ArrayList<>();

    public void addIssue(CouponIssue issue) {
        issues.add(issue);
        issue.setCoupon(this);
    }

    public void incrementIssueCount() {
        this.issuedCount++;
    }

    @Builder
    public Coupon(String title, String issueTargetType, Integer issueLimitCount, int issueUnitCount, DiscountType discountType, BigDecimal discountValue, BigDecimal maxDiscountAmount, BigDecimal minOrderAmount, CouponPeriodType usePeriodType, Instant useStartAt, Instant useEndAt, Integer validDays, CouponStatus status) {
        this.couponId = UUID.randomUUID().toString();
        this.title = title;
        this.issueTargetType = issueTargetType;
        this.issueLimitCount = issueLimitCount;
        this.issueUnitCount = issueUnitCount;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.maxDiscountAmount = maxDiscountAmount;
        this.minOrderAmount = minOrderAmount;
        this.usePeriodType = usePeriodType;
        this.useStartAt = useStartAt;
        this.useEndAt = useEndAt;
        this.validDays = validDays;
        this.status = status;
    }
}
