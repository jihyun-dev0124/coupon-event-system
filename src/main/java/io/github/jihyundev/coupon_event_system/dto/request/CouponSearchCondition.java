package io.github.jihyundev.coupon_event_system.dto.request;

import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponStatus;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.DiscountType;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter @Setter
public class CouponSearchCondition {
    private String title;
    private CouponStatus status; //ACTIVE, INACTIVE
    private String issueTargetType; //LIMIT, UNLIMIT
    private DiscountType discountType; //RATE, AMOUNT

    private LocalDateTime createdFrom;
    private LocalDateTime createdTo;

}
