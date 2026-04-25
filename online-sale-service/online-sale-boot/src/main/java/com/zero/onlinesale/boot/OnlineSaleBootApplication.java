package com.zero.onlinesale.boot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@ComponentScan(basePackages = {"com.zero.onlinesale", "com.zero.common"})
@EnableJpaRepositories(basePackages = {"com.zero.onlinesale.dataaccess", "com.zero.common.dataaccess.outbox"})
@EntityScan(basePackages = {"com.zero.onlinesale.dataaccess", "com.zero.common.dataaccess.outbox"})
public class OnlineSaleBootApplication {

    public static void main(String[] args) {
        SpringApplication.run(OnlineSaleBootApplication.class, args);
    }
}
