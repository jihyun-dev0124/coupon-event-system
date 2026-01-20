package io.github.jihyundev.coupon_event_system.domain.campaign.entity;

import io.github.jihyundev.coupon_event_system.domain.common.BaseTimeEntity;
import io.github.jihyundev.coupon_event_system.domain.coupon.entity.Coupon;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;

import java.time.Instant;

@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
@Entity
@Table(name = "tb_campaign_coupon", uniqueConstraints = @UniqueConstraint(name = "uk_campaign_coupon", columnNames = {"campaign_id", "coupon_pk"}))
public class CampaignCoupon extends BaseTimeEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="campaign_id", nullable=false)
    private Campaign campaign;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coupon_pk", nullable = false, foreignKey = @ForeignKey(name="fk_tb_campaign_coupon_coupon"))
    private Coupon coupon;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CouponStatus status;

    @Column(name = "coupon_open_at", nullable = false)
    private Instant couponOpenAt;

    @Column(name = "coupon_close_at", nullable = false)
    private Instant couponCloseAt;

    public void setCampaign(Campaign campaign) {
        this.campaign = campaign;
    }
}
