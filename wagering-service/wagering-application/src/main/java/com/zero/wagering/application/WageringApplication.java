package com.zero.wagering.application;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.zero.wagering")
@EntityScan(basePackages = "com.zero.wagering")
@EnableJpaRepositories(basePackages = "com.zero.wagering")
public class WageringApplication {

    public static void main(String[] args) {
        SpringApplication.run(WageringApplication.class, args);
    }
}
