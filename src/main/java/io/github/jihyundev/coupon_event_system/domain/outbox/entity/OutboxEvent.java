package io.github.jihyundev.coupon_event_system.domain.outbox.entity;

import io.github.jihyundev.coupon_event_system.domain.common.BaseTimeEntity;
import io.github.jihyundev.coupon_event_system.domain.outbox.enums.EventType;
import io.github.jihyundev.coupon_event_system.domain.outbox.enums.OutboxStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
@Entity
@Table(name = "tb_outbox_event",
        uniqueConstraints = @UniqueConstraint(name = "uk_outbox_event_id", columnNames = {"event_id"}))
public class OutboxEvent extends BaseTimeEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 36)
    private String eventId; //이벤트 식별자(UUID), 컨슈머 멱등/추적용

    @Column(name = "request_id", nullable = false, length = 36)
    private String requestId; //요청 멱등키(UUID), 동일 요청 재시도 시 동일 값

    @Enumerated(EnumType.STRING)
    @Column(name="event_type", nullable = false)
    private EventType eventType;

    @Column(name = "aggregate_type", nullable = false, length = 30)
    private String aggregateType; //도메인 타입 ex.COUPON, CAMPAIGN

    @Column(name = "aggregate_id", nullable = false, length = 30)
    private Long aggregateId; //도메인 PK

    @Lob
    @Column(name="payload", nullable = false)
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name="status", nullable = false, length = 15)
    private OutboxStatus status;

    @Column(name="worker_id", length = 64)
    private String workerId; //락을 획득한 워커/인스턴스 식별자(예: host+pid, instanceId)

    @Column(name="locked_at", length = 64)
    private Instant lockedAt; //워커가 이벤트를 가져가 락을 잡은 시각

    @Column(name="next_attempt_at")
    private Instant nextAttemptAt; //재시도 가능 시각(백오프 스케줄링). NULL이면 즉시 처리 대상

    @Column(name="fail_count", nullable = false)
    private int failCount; //발행 실패 횟수

    @Column(name="phblished_at")
    private Instant publishedAt; //외부 브로커/대상에 발행 완료된 시각(성공 시)

    @Version
    @Column(name="version", nullable = false)
    private Long version;

}
