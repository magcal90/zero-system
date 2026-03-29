package com.zero.wallet.boot;

import com.zero.common.application.messaging.MessagingAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.zero.wallet")
@EntityScan(basePackages = "com.zero.wallet")
@EnableJpaRepositories(basePackages = "com.zero.wallet")
@Import(MessagingAutoConfiguration.class)
public class WalletBootApplication {

    public static void main(String[] args) {
        SpringApplication.run(WalletBootApplication.class, args);
    }
}
