package com.zero.eventinfo.application;

import com.zero.common.application.messaging.MessagingAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.context.annotation.Import;

@SpringBootApplication(scanBasePackages = {"com.zero.eventinfo", "com.zero.common"})
@AutoConfigurationPackage(basePackages = "com.zero.eventinfo")
@Import(MessagingAutoConfiguration.class)
public class EventInfoServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventInfoServiceApplication.class, args);
    }
}
