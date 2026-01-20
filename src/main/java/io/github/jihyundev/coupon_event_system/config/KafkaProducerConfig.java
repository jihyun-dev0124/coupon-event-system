package io.github.jihyundev.coupon_event_system.config;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableKafka
public class KafkaProducerConfig {

    @Bean
    public ProducerFactory<String, Object> producerFactory(Environment env) {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, env.getProperty("spring.kafka.bootstrap-servers")); //kafka 서버

        //Serializer
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);

        //운영 안정성
        props.put(ProducerConfig.ACKS_CONFIG, "all"); //리더 + ISR(in-sync replica, 복제본까지 모두 기록 확인 받아야 성공처리)
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);//중복 전송 방지
        props.put(ProducerConfig.RETRIES_CONFIG, Integer.MAX_VALUE); //재시도 횟수 무제한, 타임아웃과 같이 설정해야함.
        props.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 120_000); //타임아웃 2분
        props.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, 30_000);//브로커 한번 호출에 응답 기다리는 최대 시간 30초 -> 넘으면 실패로 간주되고 retry 대상

        //idempotence 사용시 kafka가 내부적으로 안전 값으로 맞추긴 하지만, 명시해도 좋음
        props.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, 5); //순서가 중요한 경우 1. (하나의 브로커 연결에서 동시에 전송 요청 가능한 최대 개수 (ACK 받기 전 추가로 보낼 수 있는 요청의 상한))
        props.put(ProducerConfig.LINGER_MS_CONFIG, 5); //배치를 채우기 위해 producer가 메시지를 기다리는 최대 시간. 대기하며 배치를 모음
        props.put(ProducerConfig.BATCH_SIZE_CONFIG, 32_768); //32kb, 하나의 파티션에 대해 한 번에 전송할 수 있는 최대 배치 크기

        //JsonSerializer 옵션 (타입헤더 싫으면 false 권장)
        props.put(JsonSerializer.ADD_TYPE_INFO_HEADERS, false);

        return new DefaultKafkaProducerFactory<>(props);
    }

    @Bean
    public KafkaTemplate<String, Object> kafkaTemplate(ProducerFactory<String, Object> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }

}
