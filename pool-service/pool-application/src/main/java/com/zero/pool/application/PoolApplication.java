package com.zero.pool.application;

import com.zero.common.application.messaging.MessagingAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.zero.pool")
@EntityScan(basePackages = {"com.zero.pool", "com.zero.common"})
@EnableJpaRepositories(basePackages = {"com.zero.pool", "com.zero.common"})
@EnableScheduling
@Import(MessagingAutoConfiguration.class)
public class PoolApplication {

    public static void main(String[] args) {
        SpringApplication.run(PoolApplication.class, args);
    }
}
