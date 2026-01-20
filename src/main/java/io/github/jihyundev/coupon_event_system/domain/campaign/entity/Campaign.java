package io.github.jihyundev.coupon_event_system.domain.campaign.entity;

import io.github.jihyundev.coupon_event_system.domain.campaign.enums.CampaignStatus;
import io.github.jihyundev.coupon_event_system.domain.common.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "tb_campaign")
public class Campaign extends BaseTimeEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false, length = 100)
    private String title;

    @Column(name = "open_at", nullable = false)
    private Instant openAt;

    @Column(name = "close_at")
    private Instant closeAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CampaignStatus status;

    @OneToMany(mappedBy = "campaign")
    private List<CampaignCoupon> coupons = new ArrayList<>();

    public void addCoupon(CampaignCoupon campaignCoupon) {
        coupons.add(campaignCoupon);
        campaignCoupon.setCampaign(this);
    }

}
