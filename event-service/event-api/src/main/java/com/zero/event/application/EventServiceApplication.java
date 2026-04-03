package com.zero.event.application;

import com.zero.common.application.messaging.MessagingAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {"com.zero.event", "com.zero.common"})
@EnableJpaRepositories(basePackages = {"com.zero.event.dataaccess", "com.zero.common.dataaccess"})
@EntityScan(basePackages = {"com.zero.event.dataaccess", "com.zero.common.dataaccess"})
@Import(MessagingAutoConfiguration.class)
public class EventServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventServiceApplication.class, args);
    }
}
