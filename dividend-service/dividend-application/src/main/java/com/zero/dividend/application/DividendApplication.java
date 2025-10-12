package com.zero.dividend.application;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.zero.dividend")
@EntityScan(basePackages = {"com.zero.dividend", "com.zero.common"})
@EnableJpaRepositories(basePackages = {"com.zero.dividend", "com.zero.common"})
public class DividendApplication {

    public static void main(String[] args) {
        SpringApplication.run(DividendApplication.class, args);
    }
}
