package io.github.jihyundev.coupon_event_system.domain.coupon.repository;

import io.github.jihyundev.coupon_event_system.domain.coupon.entity.CouponIssue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface CouponIssueRepository extends JpaRepository<CouponIssue, Long> {
    boolean existsByRequestId(String requestId);


}
