package io.github.jihyundev.coupon_event_system.domain.coupon.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.jihyundev.coupon_event_system.domain.coupon.event.CouponIssueRequestEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class CouponIssueConsumer {
    private final CouponIssueHandler couponIssueHandler;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "coupon.issue.requested",
            groupId = "coupon-issue-consumer",
            containerFactory = "kafkaListenerContainerFactory")
    public void onMessage(Map<String, Object> payload) {
        String eventType = String.valueOf(payload.get("eventType"));

        if(!"COUPON_ISSUE_REQUESTED".equals(eventType)) {
            throw new IllegalArgumentException("Invalid eventType: " + eventType);
        }

        CouponIssueRequestEvent event = objectMapper.convertValue(payload, CouponIssueRequestEvent.class);
        couponIssueHandler.handle(event);
    }


}
