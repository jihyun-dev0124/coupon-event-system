package io.github.jihyundev.coupon_event_system.domain.coupon.repository;

import io.github.jihyundev.coupon_event_system.domain.coupon.entity.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, Long>, CouponRepositoryCustom {
    Optional<Coupon> findByCouponId(String couponId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        update Coupon c
        set c.remainCount = c.remainCount - 1
        where c.id = :couponPk
        and c.issueTargetType = 'LIMIT'
        and c.remainCount > 0
    """)
    int decreaseRemainCount(@Param("couponPk") Long couponPk);
}
