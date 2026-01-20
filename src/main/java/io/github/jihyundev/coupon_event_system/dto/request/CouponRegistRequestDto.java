package io.github.jihyundev.coupon_event_system.dto.request;

import io.github.jihyundev.coupon_event_system.domain.coupon.entity.Coupon;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponPeriodType;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponStatus;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.DiscountType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Data
@NoArgsConstructor
@ValidCouponPeriod
public class CouponRegistRequestDto {
    @NotBlank
    private String title;
    private String issueTargetType;
    private Integer issueLimitCount;
    private int issueUnitCount;
    private DiscountType discountType;//할인타입(RATE, AMOUNT)
    private BigDecimal discountValue;
    private BigDecimal maxDiscountAmount;
    private BigDecimal minOrderAmount;

    @NotNull
    private CouponPeriodType usePeriodType; //쿠폰 사용 기간 타입
    private LocalDateTime useStartAt;
    private LocalDateTime useEndAt;
    private Integer validDays; //발급 후 N일

    private CouponStatus status;

    @Builder
    public CouponRegistRequestDto(String title, String issueTargetType, Integer issueLimitCount, int issueUnitCount, DiscountType discountType, BigDecimal discountValue, BigDecimal maxDiscountAmount, BigDecimal minOrderAmount, CouponPeriodType usePeriodType, LocalDateTime useStartAt, LocalDateTime useEndAt, Integer validDays, CouponStatus status) {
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

    public Coupon toEntity() {
        return Coupon.builder()
                .title(title)
                .issueTargetType(issueTargetType)
                .issueLimitCount(issueLimitCount)
                .issueUnitCount(issueUnitCount)
                .discountType(discountType)
                .discountValue(discountValue)
                .maxDiscountAmount(maxDiscountAmount)
                .minOrderAmount(minOrderAmount)
                .usePeriodType(usePeriodType)
                .useStartAt(toInstant(useStartAt))
                .useEndAt(toInstant(useEndAt))
                .validDays(validDays)
                .status(status)
                .build();
    }

    private Instant toInstant(LocalDateTime time) {
        return time == null ? null : time.atZone(ZoneOffset.UTC).toInstant();
        // 또는 ZoneOffset.UTC 고정
    }
}
