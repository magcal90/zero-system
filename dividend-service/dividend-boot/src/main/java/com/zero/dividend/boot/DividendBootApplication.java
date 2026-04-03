package com.zero.dividend.boot;

import com.zero.common.application.messaging.MessagingAutoConfiguration;
import com.zero.dividend.application.DividendApplication;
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
        basePackages = {"com.zero.dividend", "com.zero.common"},
        excludeFilters = @Filter(type = FilterType.ASSIGNABLE_TYPE, classes = DividendApplication.class)
)
@EntityScan(basePackages = {"com.zero.dividend", "com.zero.common.dataaccess"})
@EnableJpaRepositories(basePackages = {"com.zero.dividend", "com.zero.common.dataaccess"})
@Import(MessagingAutoConfiguration.class)
public class DividendBootApplication {

    public static void main(String[] args) {
        SpringApplication.run(DividendBootApplication.class, args);
    }
}
