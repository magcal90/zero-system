package com.zero.wagering.boot;

import com.zero.common.application.messaging.MessagingAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.zero.wagering")
@EntityScan(basePackages = {"com.zero.wagering", "com.zero.common"})
@EnableJpaRepositories(basePackages = {"com.zero.wagering", "com.zero.common"})
@EnableScheduling
@Import(MessagingAutoConfiguration.class)
public class WageringBootApplication {

    public static void main(String[] args) {
        SpringApplication.run(WageringBootApplication.class, args);
    }
}
