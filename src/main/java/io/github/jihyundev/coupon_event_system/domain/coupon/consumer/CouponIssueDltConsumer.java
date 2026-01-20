package io.github.jihyundev.coupon_event_system.domain.coupon.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.jihyundev.coupon_event_system.common.KafkaPartitionKey;
import io.github.jihyundev.coupon_event_system.domain.coupon.event.CouponIssueRequestEvent;
import io.github.jihyundev.coupon_event_system.domain.coupon.service.CouponRedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.handler.annotation.Headers;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class CouponIssueDltConsumer {
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "coupon.issue.requested.DLT",
            groupId = "coupon-issue-dlt-consumer",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onDlt(@Payload Object payload, @Headers Map<String, Object> headers) {
        CouponIssueRequestEvent event = convert(payload);

        String exceptionClass = header(headers, "kafka_dlt-exception-fqcn");
        String exceptionMessage = header(headers, "kafka_dlt-exception-message");
        String originalTopic = header(headers, "kafka_dlt-original-topic");

        log.error("DLT consumed. requestId={}, couponId={}, memberId={}, ex={}, msg={}",
                event.getRequestId(), event.getCouponId(), event.getMemberId(), exceptionClass, exceptionMessage);

        //재시도 불가 오류
        if (!isRetryable(exceptionClass)) {
            notifyFailure(event, "NON_RETRYABLE", exceptionMessage);
            return;
        }

        //재시도 초과
        if (!incrementRetryCount(event.getRequestId())) {
            notifyFailure(event, "RETRY_EXCEEDED", exceptionMessage);
            return;
        }

        //재발행
        retry(event);
    }

    /**
     * 재시도 횟수 제한 - 최대 3회
     * @param requestId
     * @return
     */
    private boolean incrementRetryCount(String requestId) {
        String key = "coupon:dlt:retry:" + requestId;
        Long count = redis.opsForValue().increment(key);
        redis.expire(key, Duration.ofHours(24));
        return count <= 3; //최대 3회
    }

    /**
     * 알림처리
     * @param event
     * @param reason
     * @param detail
     */
    private void notifyFailure(CouponIssueRequestEvent event, String reason, String detail) {
        //slack 등,,
        log.info("[쿠폰 발급 DLT 실패] requestId={}, couponId={}, memberId={}, reason={}, detail={}"
            , event.getRequestId(), event.getCouponId(), event.getMemberId(), reason, detail);
    }

    /**
     * 재발행 로직
     * @param event
     */
    private void retry(CouponIssueRequestEvent event) {
        log.info("Retry issue event. requestId={}", event.getRequestId());
        kafkaTemplate.send("coupon.issue.requested", event.getCouponId(), event)
                .whenComplete((r, ex) -> {
                    if (ex == null) {
                        log.info("Retry success. requestId={}", event.getRequestId());
                    } else{
                        log.error("Retry failure. requestId={}", event.getRequestId(), ex);
                        notifyFailure(event, "RETRY_FAILED", ex.getMessage());
                    }
                });
    }

    /**
     * 재시도 판단 로직
     * @param exceptionClass
     * @return
     */
    private boolean isRetryable(String exceptionClass) {
        if(exceptionClass == null) return false;
        return exceptionClass.contains("DataAccess")
                || exceptionClass.contains("Deadlock")
                || exceptionClass.contains("Timeout")
                || exceptionClass.contains("Transient");
    }

    /**
     * header 정보
     * @param headers
     * @param key
     * @return
     */
    private String header(Map<String, Object> headers, String key) {
        Object value = headers.get(key);
        return value != null ? value.toString() : null;
    }

    private CouponIssueRequestEvent convert(Object payload) {
        return objectMapper.convertValue(payload, CouponIssueRequestEvent.class);
    }
}
