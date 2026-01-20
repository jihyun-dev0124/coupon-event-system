package io.github.jihyundev.coupon_event_system.dto.response;

import com.querydsl.core.annotations.QueryProjection;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponPeriodType;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponStatus;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.DiscountType;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

@Getter
public class CouponListRow {
    private Long id;
    private String couponId;
    private String title;
    private CouponStatus status;

    private String issueTargetType;
    private Integer issueLimitCount;
    private int issueUnitCount;
    private DiscountType discountType;//할인타입(RATE, AMOUNT)
    private BigDecimal discountValue;
    private BigDecimal maxDiscountAmount;
    private BigDecimal minOrderAmount;
    private CouponPeriodType usePeriodType; //쿠폰 사용 기간 타입
    private Instant useStartAt;
    private Instant useEndAt;
    private Integer validDays; //발급 후 N일
    private int issuedCount;
    private Instant createdAt;

    @QueryProjection
    public CouponListRow(Long id, String couponId, String title, CouponStatus status, String issueTargetType, Integer issueLimitCount, int issueUnitCount, DiscountType discountType, BigDecimal discountValue, BigDecimal maxDiscountAmount, BigDecimal minOrderAmount, CouponPeriodType usePeriodType, Instant useStartAt, Instant useEndAt, Integer validDays, int issuedCount, Instant createdAt) {
        this.id = id;
        this.couponId = couponId;
        this.title = title;
        this.status = status;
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
        this.issuedCount = issuedCount;
        this.createdAt = createdAt;
    }
}
