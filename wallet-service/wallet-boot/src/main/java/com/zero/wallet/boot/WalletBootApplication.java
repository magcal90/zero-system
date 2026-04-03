package com.zero.wallet.boot;

import com.zero.common.application.messaging.MessagingAutoConfiguration;
import com.zero.wallet.application.WalletApplication;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@ComponentScan(
        basePackages = {"com.zero.wallet", "com.zero.common"},
        excludeFilters = @Filter(type = FilterType.ASSIGNABLE_TYPE, classes = WalletApplication.class)
)
@EntityScan(basePackages = {"com.zero.wallet", "com.zero.common.dataaccess"})
@EnableJpaRepositories(basePackages = {"com.zero.wallet", "com.zero.common.dataaccess"})
@Import(MessagingAutoConfiguration.class)
public class WalletBootApplication {

    public static void main(String[] args) {
        SpringApplication.run(WalletBootApplication.class, args);
    }
}
