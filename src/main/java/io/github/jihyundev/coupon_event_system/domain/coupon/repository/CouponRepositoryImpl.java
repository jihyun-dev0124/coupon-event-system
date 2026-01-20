package io.github.jihyundev.coupon_event_system.domain.coupon.repository;

import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;

import io.github.jihyundev.coupon_event_system.domain.coupon.entity.QCoupon;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponStatus;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.DiscountType;
import io.github.jihyundev.coupon_event_system.dto.request.CouponSearchCondition;
import io.github.jihyundev.coupon_event_system.dto.response.CouponListRow;
import io.github.jihyundev.coupon_event_system.dto.response.QCouponListRow;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static io.github.jihyundev.coupon_event_system.domain.coupon.entity.QCoupon.coupon;


@Repository
@RequiredArgsConstructor
public class CouponRepositoryImpl implements CouponRepositoryCustom{
    private final JPAQueryFactory queryFactory;

    @Override
    public Page<CouponListRow> search(CouponSearchCondition cond, Pageable pageable) {
        List<CouponListRow> content = queryFactory
                .select(new QCouponListRow(
                        coupon.id,
                        coupon.couponId,
                        coupon.title,
                        coupon.status,
                        coupon.issueTargetType,
                        coupon.issueLimitCount,
                        coupon.issueUnitCount,
                        coupon.discountType,
                        coupon.discountValue,
                        coupon.maxDiscountAmount,
                        coupon.minOrderAmount,
                        coupon.usePeriodType,
                        coupon.useStartAt,
                        coupon.useEndAt,
                        coupon.validDays,
                        coupon.issuedCount,
                        coupon.createdAt
                ))
                .from(coupon)
                .where(
                        titleContains(cond.getTitle(), coupon),
                        statusEq(cond.getStatus(), coupon),
                        issueTargetTypeEq(cond.getIssueTargetType(), coupon),
                        discountTypeEq(cond.getDiscountType(), coupon),
                        createdBetween(cond.getCreatedFrom(), cond.getCreatedTo(), coupon)
                )
                .orderBy(toOrderSpecifier(pageable.getSort(), coupon))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        //count는 조건이 단순하면 별도 count 쿼리
        Long total = queryFactory
                .select(coupon.count())
                .from(coupon)
                .where(
                        titleContains(cond.getTitle(), coupon),
                        statusEq(cond.getStatus(), coupon),
                        issueTargetTypeEq(cond.getIssueTargetType(), coupon),
                        discountTypeEq(cond.getDiscountType(), coupon),
                        createdBetween(cond.getCreatedFrom(), cond.getCreatedTo(), coupon)
                )
                .fetchOne();

        long totalCount = total == null ? 0 : total;
        return new PageImpl<>(content, pageable, totalCount);
    }

    private BooleanExpression titleContains(String title, QCoupon coupon) {
        return (title == null || title.isBlank()) ? null : coupon.title.contains(title.trim());
    }

    private BooleanExpression statusEq(CouponStatus status, QCoupon coupon) {
        return (status == null) ? null : coupon.status.eq(status);
    }

    private BooleanExpression issueTargetTypeEq(String issueTargetType, QCoupon coupon) {
        return (issueTargetType == null || issueTargetType.isBlank()) ? null : coupon.issueTargetType.eq(issueTargetType);
    }

    private BooleanExpression discountTypeEq(DiscountType discountType, QCoupon coupon) {
        return discountType == null ? null : coupon.discountType.eq(discountType);
    }

    private BooleanExpression createdBetween(LocalDateTime from, LocalDateTime to, QCoupon coupon) {
        ZoneId zone = ZoneId.systemDefault();
        Instant fromInstant = (from == null) ? null : from.atZone(zone).toInstant();
        Instant toInstant = (to == null) ? null : to.atZone(zone).toInstant();

        if(fromInstant == null && toInstant == null) return null;
        if(fromInstant != null && toInstant == null) return coupon.createdAt.goe(fromInstant);
        if(toInstant != null && fromInstant == null) return coupon.createdAt.loe(toInstant);
        return coupon.createdAt.between(fromInstant, toInstant);
    }

    private OrderSpecifier<?>[] toOrderSpecifier(Sort sort, QCoupon coupon) {
        if(sort == null || sort.isUnsorted()) {
            return new OrderSpecifier[]{coupon.createdAt.desc(), coupon.id.desc()};
        }

        List<OrderSpecifier<?>> orders = new ArrayList<>();
        for (Sort.Order o : sort) {
            Order direction = o.isAscending() ? Order.ASC : Order.DESC;
            String prop = o.getProperty();

            switch (prop) {
                case "createdAt" -> orders.add(new OrderSpecifier<>(direction, coupon.createdAt));
                case "id" -> orders.add(new OrderSpecifier<>(direction, coupon.id));
                case "title" -> orders.add(new OrderSpecifier<>(direction, coupon.title));
                default -> {}
            }
        }

        if(orders.isEmpty()) {
            orders.add(coupon.createdAt.desc());
            orders.add(coupon.id.desc());
        }
        return orders.toArray(new OrderSpecifier[0]);
    }
}
