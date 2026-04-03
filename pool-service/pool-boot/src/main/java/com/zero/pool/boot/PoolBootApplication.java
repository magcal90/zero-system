package com.zero.pool.boot;

import com.zero.common.application.messaging.MessagingAutoConfiguration;
import com.zero.pool.application.PoolApplication;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ComponentScan(
        basePackages = {"com.zero.pool", "com.zero.common"},
        excludeFilters = @Filter(type = FilterType.ASSIGNABLE_TYPE, classes = PoolApplication.class)
)
@EntityScan(basePackages = {"com.zero.pool", "com.zero.common.dataaccess"})
@EnableJpaRepositories(basePackages = {"com.zero.pool", "com.zero.common.dataaccess"})
@EnableScheduling
@Import(MessagingAutoConfiguration.class)
public class PoolBootApplication {

    public static void main(String[] args) {
        SpringApplication.run(PoolBootApplication.class, args);
    }
}
