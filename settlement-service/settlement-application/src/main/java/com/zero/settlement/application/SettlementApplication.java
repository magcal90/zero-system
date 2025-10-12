package com.zero.settlement.application;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.zero.settlement")
@EntityScan(basePackages = {"com.zero.settlement", "com.zero.common"})
@EnableJpaRepositories(basePackages = {"com.zero.settlement", "com.zero.common"})
public class SettlementApplication {

    public static void main(String[] args) {
        SpringApplication.run(SettlementApplication.class, args);
    }
}
