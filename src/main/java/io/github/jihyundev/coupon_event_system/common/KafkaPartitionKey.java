package io.github.jihyundev.coupon_event_system.common;

import org.springframework.stereotype.Component;

@Component
public class KafkaPartitionKey {
    private final static int SHARD_COUNT = 3;
    private KafkaPartitionKey() {}
    public static String partitionKey(String couponId, Long memberId) {
        int shard = Math.floorMod(memberId.hashCode(), SHARD_COUNT);
        return couponId + ":" + shard;
    }
}
