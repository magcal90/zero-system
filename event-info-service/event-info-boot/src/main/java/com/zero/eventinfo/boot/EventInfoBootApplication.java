package com.zero.eventinfo.boot;

import com.zero.common.application.messaging.MessagingAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@ComponentScan(basePackages = {"com.zero.eventinfo", "com.zero.common"})
@AutoConfigurationPackage(basePackages = "com.zero.eventinfo")
@Import(MessagingAutoConfiguration.class)
public class EventInfoBootApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventInfoBootApplication.class, args);
    }
}
