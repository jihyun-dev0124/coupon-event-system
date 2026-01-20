package io.github.jihyundev.coupon_event_system.dto.request;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = CouponPeriodValidator.class)
public @interface ValidCouponPeriod {
    String message() default "쿠폰 사용 기간 설정이 올바르지 않습니다.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
