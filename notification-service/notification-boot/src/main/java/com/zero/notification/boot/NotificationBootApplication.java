package com.zero.notification.boot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@ComponentScan(basePackages = {"com.zero.notification", "com.zero.common"})
@ConfigurationPropertiesScan("com.zero.notification")
@EntityScan(basePackages = {"com.zero.notification", "com.zero.common.dataaccess"})
@EnableJpaRepositories(basePackages = {"com.zero.notification", "com.zero.common.dataaccess"})
public class NotificationBootApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationBootApplication.class, args);
    }
}
