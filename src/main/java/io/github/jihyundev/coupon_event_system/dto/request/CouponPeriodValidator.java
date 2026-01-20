package io.github.jihyundev.coupon_event_system.dto.request;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CouponPeriodValidator implements ConstraintValidator<ValidCouponPeriod, CouponRegistRequestDto> {
    @Override
    public boolean isValid(CouponRegistRequestDto dto, ConstraintValidatorContext context) {
        if (dto.getUsePeriodType() == null) return true;

        switch (dto.getUsePeriodType()) {
            case ALWAYS:
                return dto.getUseStartAt() == null
                        && dto.getUseEndAt() == null
                        && dto.getValidDays() == null;

            case AFTER_ISSUE_DAYS:
                return dto.getValidDays() != null
                        && dto.getValidDays() > 0;

            case FIXED_PERIOD:
                return dto.getUseStartAt() != null
                        && dto.getUseEndAt() != null
                        && dto.getUseStartAt().isBefore(dto.getUseEndAt());
            default:
                return false;
        }
    }
}
