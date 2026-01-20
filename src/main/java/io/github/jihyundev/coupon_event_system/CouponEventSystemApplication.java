package io.github.jihyundev.coupon_event_system;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.scheduling.annotation.EnableScheduling;


@EnableScheduling
@EnableJpaAuditing
@SpringBootApplication
public class CouponEventSystemApplication {

	public static void main(String[] args) {
		SpringApplication.run(CouponEventSystemApplication.class, args);
	}

}
