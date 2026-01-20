package io.github.jihyundev.coupon_event_system.domain.coupon.repository;

import io.github.jihyundev.coupon_event_system.dto.request.CouponSearchCondition;
import io.github.jihyundev.coupon_event_system.dto.response.CouponListRow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CouponRepositoryCustom {
    Page<CouponListRow> search(CouponSearchCondition cond, Pageable pageable);
}
