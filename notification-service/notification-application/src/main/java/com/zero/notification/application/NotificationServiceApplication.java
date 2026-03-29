package com.zero.notification.application;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {"com.zero.notification", "com.zero.common"})
@ConfigurationPropertiesScan("com.zero.notification")
@EntityScan(basePackages = {"com.zero.notification", "com.zero.common"})
@EnableJpaRepositories(basePackages = {"com.zero.notification", "com.zero.common"})
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
