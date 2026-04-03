package com.zero.settlement.boot;

import com.zero.common.application.messaging.MessagingAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {"com.zero.settlement", "com.zero.common"})
@EntityScan(basePackages = {"com.zero.settlement", "com.zero.common.dataaccess"})
@EnableJpaRepositories(basePackages = {"com.zero.settlement", "com.zero.common.dataaccess"})
@Import(MessagingAutoConfiguration.class)
public class SettlementBootApplication {

    public static void main(String[] args) {
        SpringApplication.run(SettlementBootApplication.class, args);
    }
}
