package io.github.jihyundev.coupon_event_system.domain.coupon.scheduler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.jihyundev.coupon_event_system.common.KafkaPartitionKey;
import io.github.jihyundev.coupon_event_system.domain.coupon.event.CouponIssueRequestEvent;
import io.github.jihyundev.coupon_event_system.domain.coupon.service.CouponRedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class CouponPendingRetryWorker {
    private static final String PENDING_KEY = "coupon:pending:*";
    private static final String PENDING_KEY_PREFIX = "coupon:pending:";
    private static final String RETRY_LOCK_PREFIX = "coupon:pending:retry-lock:";
    private static final int SCAN_COUNT = 200;

    //재시도 최소 대기 시간
    private static final long MIN_DELAY_MILLIS = 60_000L; //1분
    //재시도 락 TTL(워커 중복 실행/다중 인스턴스 방지)
    private static final Duration RETRY_LOCK_TTL = Duration.ofSeconds(15);

    private final StringRedisTemplate redis;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final CouponRedisService couponRedisService;

    @Scheduled(fixedDelay = 30_000) //30초마다
    public void retryPending() {
        ScanOptions options = ScanOptions.scanOptions()
                .match(PENDING_KEY)
                .count(SCAN_COUNT)
                .build();

        try (Cursor<byte[]> cursor = redis.getConnectionFactory().getConnection().scan(options)){
            while (cursor.hasNext()) {
                String pendingKey = new String(cursor.next(), StandardCharsets.UTF_8);
                processPendingSafely(pendingKey);
            }
        }catch (Exception e) {
            log.error("Pending retry worker faild", e);
        }

    }

    private void processPendingSafely(String pendingKey) {
        try {
            processPending(pendingKey);
        }catch (Exception e) {
            //개별 pending 처리 실패가 워커 전체를 멈추지 않도록 방어
            log.error("Pending retry worker faild. pendingKey={}", pendingKey, e);
        }
    }

    private void processPending(String pendingKey) throws Exception {
        if(!pendingKey.startsWith(PENDING_KEY_PREFIX)) return;

        String requestId = pendingKey.substring(PENDING_KEY_PREFIX.length());

        //retry lock: 다중 인스턴스/동시 처리 방지
        String lockKey = RETRY_LOCK_PREFIX + requestId;
        Boolean locked = redis.opsForValue().setIfAbsent(lockKey, "1", RETRY_LOCK_TTL);

        if(!Boolean.TRUE.equals(locked)) return;

        String value = redis.opsForValue().get(pendingKey);
        if(value == null) return; //이미 처리됨.

        if (value.isBlank() || value.charAt(0) != '{') {
            log.warn("Invalid pending format. pendingKey={}, value={}", pendingKey, value);
            return;
        }

        Map<String, Object> pending = objectMapper.readValue(value, new TypeReference<>() {});
        String couponId = String.valueOf(pending.get("couponId"));
        Long memberId = Long.valueOf(String.valueOf(pending.get("memberId")));
        Long createdAt = Long.valueOf(String.valueOf(pending.get("createdAtMilli")));

        Long now = Instant.now().toEpochMilli();
        //최소 대기 시간(1분) 지나지 않았으면 재발행하지 않음.
        if (now < createdAt + MIN_DELAY_MILLIS) return;

        CouponIssueRequestEvent event = CouponIssueRequestEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("COUPON_ISSUE_REQUESTED")
                .schemaVersion(1)
                .requestId(requestId)
                .couponId(couponId)
                .memberId(memberId)
                .occurredAt(LocalDateTime.now())
                .build();

        kafkaTemplate.send("coupon.issue.requested", couponId, event)
                .whenComplete((r, ex) -> {
                    if (ex == null) {
                        couponRedisService.deletePending(requestId);
                        log.info("Pending retry success. requestId={}", requestId);
                    }else{
                        log.warn("Pending retry failed. requestId={}", requestId, ex);
                    }
                });

    }

}
