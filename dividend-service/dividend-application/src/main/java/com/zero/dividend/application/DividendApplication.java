package com.zero.dividend.application;

import com.zero.common.application.messaging.MessagingAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.zero.dividend")
@EntityScan(basePackages = {"com.zero.dividend", "com.zero.common"})
@EnableJpaRepositories(basePackages = {"com.zero.dividend", "com.zero.common"})
@Import(MessagingAutoConfiguration.class)
public class DividendApplication {

    public static void main(String[] args) {
        SpringApplication.run(DividendApplication.class, args);
    }
}
