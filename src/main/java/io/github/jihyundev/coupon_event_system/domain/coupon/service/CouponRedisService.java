package io.github.jihyundev.coupon_event_system.domain.coupon.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.jihyundev.coupon_event_system.domain.coupon.entity.Coupon;
import io.github.jihyundev.coupon_event_system.domain.coupon.enums.CouponIssueCheckResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class CouponRedisService {
    private final StringRedisTemplate redis;
    private final DefaultRedisScript<String> couponRedisScript;
    private final ObjectMapper objectMapper;

    private String metaKey(String couponId) {
        return "coupon:meta:" + couponId;
    }
    private String stockKey(String couponId) {
        return "coupon:stock:" + couponId;
    }
    private String issuedKey(String couponId) {
        return "coupon:issued:" + couponId;
    }
    private String statusKey(String couponId, Long memberId) {
        return "coupon:status:" + couponId + ":" + memberId;
    }

    private String pendingKey(String requestId) {
        return "coupon:pending:" + requestId;
    }

    /**
     * 쿠폰 발급 신청
     * @param couponId
     * @param memberId
     * @param requestId
     * @return
     */
    public CouponIssueCheckResult tryIssue(String couponId, Long memberId, String requestId) {
        String result = "";
        try {
            result = (String) redis.execute(
                    couponRedisScript,
                    List.of(metaKey(couponId), issuedKey(couponId), stockKey(couponId)),
                    String.valueOf(memberId),
                    requestId);
        } catch (DataAccessException e) {
            log.error("Redis failed. keys={}, memberId={}, requestId={}",
                    List.of(metaKey(couponId), stockKey(couponId), issuedKey(couponId)),
                    memberId, requestId, e);
            throw new RedisIssueException("REDIS_ERROR", e);
        }

        if (result == null || result.isEmpty()) {
            throw new RedisIssueException("REDIS_NULL", null);
        }

        if("OK".equals(result)) {
            try {
                redis.opsForValue().set(statusKey(couponId, memberId), "ISSUED", Duration.ofMinutes(30));
            } catch (DataAccessException e) {
                log.error("Redis status set failed. couponId={}, memberId={}, requestId={}", couponId, memberId, requestId, e);
                throw new RedisIssueException("REDIS_ERROR", e);
            }
        }

        return CouponIssueCheckResult.valueOf(result);
    }

    /**
     * 쿠폰 발급 확정 저장
     * @param couponId
     * @param memberId
     */
    public void setStatusComfirmed(String couponId, Long memberId) {
        redis.opsForValue().set(statusKey(couponId, memberId), "CONFIRMED", Duration.ofMinutes(30));
    }

    /**
     * 요청 처리 상태
     * -> DB 반영 후 삭제
     * @param requestId
     * @param couponId
     * @param memberId
     */
    public void setPending(String requestId, String couponId, Long memberId) {
        Map<String, Object> pending = new HashMap<>();
        pending.put("couponId", couponId);
        pending.put("memberId", memberId);
        pending.put("createdAtMilli", Instant.now().toEpochMilli());
        try {
            redis.opsForValue().set(
                    pendingKey(requestId),
                    objectMapper.writeValueAsString(pending),
                    Duration.ofMinutes(30)
            );
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("pending json serialize failed", e);
        }
    }

    public void deletePending(String requestId) {
        redis.delete(pendingKey(requestId));
    }

    /**
     * 쿠폰 정보 redis 저장
     * @param coupon
     */
    public void setCouponRedisScript(Coupon coupon) {
        String metaKey = metaKey(coupon.getCouponId());
        String stockKey = stockKey(coupon.getCouponId());

        Instant open = Instant.now();
        long openEpochSecond = open.getEpochSecond();
        Instant end = open.plus(Duration.ofDays(7));
        long endEpochSecond = end.getEpochSecond();

        redis.opsForHash().put(metaKey, "open_at", String.valueOf(openEpochSecond));
        redis.opsForHash().put(metaKey, "closed_at", String.valueOf(endEpochSecond));
        redis.opsForHash().put(metaKey, "limit_type", coupon.getIssueTargetType());
        redis.expireAt(metaKey, Date.from(end));

        redis.opsForValue().set(stockKey, String.valueOf(coupon.getIssueLimitCount()));
        redis.expireAt(stockKey, Date.from(end));
    }

}
