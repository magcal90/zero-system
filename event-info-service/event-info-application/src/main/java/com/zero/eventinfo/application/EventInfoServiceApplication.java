package com.zero.eventinfo.application;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.zero.eventinfo")
public class EventInfoServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventInfoServiceApplication.class, args);
    }
}
