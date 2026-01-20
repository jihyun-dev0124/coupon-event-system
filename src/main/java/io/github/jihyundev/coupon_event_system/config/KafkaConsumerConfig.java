package io.github.jihyundev.coupon_event_system.config;

import com.querydsl.core.annotations.Config;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableKafka
public class KafkaConsumerConfig {
    @Bean
    public ConsumerFactory<String, Object> consumerFactory(Environment env) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, env.getProperty("spring.kafka.bootstrap-servers"));
        //그룹 ID는 env/프로파일 별로 분리 권장
        props.put(ConsumerConfig.GROUP_ID_CONFIG, env.getProperty("spring.kafka.consumer.group-id", "coupon-issue-consumer"));

        //안정성 : "처리 성공 후 커밋"을 위해 auto commit 끔
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");

        //리밸런스/정지 최소화: cooperative sticky 권장
        props.put(ConsumerConfig.PARTITION_ASSIGNMENT_STRATEGY_CONFIG, "org.apache.kafka.clients.consumer.CooperativeStickyAssignor");

        //폴링 튜닝 : 배치 크기/처리 시간에 맞게 조정
        props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 300); //한 번에 300개까지
        props.put(ConsumerConfig.MAX_POLL_INTERVAL_MS_CONFIG, 300_000); //처리 오래 걸리면 늘림 (기본 5분)
        props.put(ConsumerConfig.SESSION_TIMEOUT_MS_CONFIG, 10_000);
        props.put(ConsumerConfig.HEARTBEAT_INTERVAL_MS_CONFIG, 3_000);

        //네트워크/로드 관련(선택)
        props.put(ConsumerConfig.FETCH_MIN_BYTES_CONFIG, 1);
        props.put(ConsumerConfig.FETCH_MAX_WAIT_MS_CONFIG, 500);

        //Deserializer: 역직렬화 에러를 핸들링하기 위해 ErrorHandlerDeserializer 사용 권장
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);

        props.put(ErrorHandlingDeserializer.KEY_DESERIALIZER_CLASS, StringDeserializer.class);
        props.put(ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, JsonDeserializer.class);

        //JsonDeserializer 안전 설정
        props.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        props.put(JsonDeserializer.TRUSTED_PACKAGES, env.getProperty("spring.kafka.consumer.trusted-packages", "io.github.jihyundev.coupon_event_system.*"));
        props.put(JsonDeserializer.VALUE_DEFAULT_TYPE, env.getProperty("spring.kafka.consumer.default-type", "java.util.Map"));

        return new DefaultKafkaConsumerFactory<>(props);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, Object> kafkaListenerContainerFactory(
            ConsumerFactory<String, Object> consumerFactory,
            CommonErrorHandler commonErrorHandler
    ){
        ConcurrentKafkaListenerContainerFactory<String, Object> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);

        //처리 완료 후 ack 하는 방식 권장: RECORD 단위
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);

        //동시성: 파티션 수 이하로 설정(예: 6 partitions -> concurrency 3~6), 같은 리스너 동시에 3개 스레드로 실행
        factory.setConcurrency(3);

        //에러 핸들러
        factory.setCommonErrorHandler(commonErrorHandler);

        return factory;
    }

    @Bean
    public CommonErrorHandler commonErrorHandler(KafkaTemplate<String, Object> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                //기본: 원본 토픽 + ".DLT"로 보냄. 필요하면 토픽 명 규칙 커스텀
                ((record, e) -> new TopicPartition(record.topic() + ".DLT", record.partition())));

        //재시도 백오프 (예: 1초, 2초, 4초.. 최대 10초)
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(3); //최대 재시도 3회
        backOff.setInitialInterval(1_000L); //첫번째 재시도까지 대기 시간 1초
        backOff.setMultiplier(2.0);//재시도할 때마다 대기 시간 2배씩 증가
        backOff.setMaxInterval(10_000L); //재시도 간격의 최대값을 10초로 제한.

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backOff);

        //재시도해도 소용없는 예외는 즉시 DLT로 (예: 데이터 포맷 문제, 검증 실패 등)
        errorHandler.addNotRetryableExceptions(
                DeserializationException.class,
                IllegalArgumentException.class
        );

        return errorHandler;
    }
}
