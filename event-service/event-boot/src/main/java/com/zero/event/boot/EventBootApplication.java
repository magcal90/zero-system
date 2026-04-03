package com.zero.event.boot;

import com.zero.common.application.messaging.MessagingAutoConfiguration;
import com.zero.event.application.EventServiceApplication;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@ComponentScan(
        basePackages = {"com.zero.event", "com.zero.common"},
        excludeFilters = @Filter(type = FilterType.ASSIGNABLE_TYPE, classes = EventServiceApplication.class)
)
@EnableJpaRepositories(basePackages = {"com.zero.event.dataaccess", "com.zero.common.dataaccess"})
@EntityScan(basePackages = {"com.zero.event.dataaccess", "com.zero.common.dataaccess"})
@Import(MessagingAutoConfiguration.class)
public class EventBootApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventBootApplication.class, args);
    }
}
