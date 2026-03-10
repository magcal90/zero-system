package com.zero.wallet.application;

import com.zero.common.application.messaging.MessagingAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.zero.wallet")
@EntityScan(basePackages = {"com.zero.wallet", "com.zero.common"})
@EnableJpaRepositories(basePackages = {"com.zero.wallet", "com.zero.common"})
@Import(MessagingAutoConfiguration.class)
public class WalletApplication {

    public static void main(String[] args) {
        SpringApplication.run(WalletApplication.class, args);
    }
}
