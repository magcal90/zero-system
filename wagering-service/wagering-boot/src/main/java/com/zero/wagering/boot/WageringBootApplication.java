package com.zero.wagering.boot;

import com.zero.common.application.messaging.MessagingAutoConfiguration;
import com.zero.wagering.application.WageringApplication;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(excludeName = "org.springframework.grpc.autoconfigure.server.security.GrpcSecurityAutoConfiguration")
@ComponentScan(
        basePackages = {"com.zero.wagering", "com.zero.common"},
        excludeFilters = @Filter(type = FilterType.ASSIGNABLE_TYPE, classes = WageringApplication.class)
)
@EntityScan(basePackages = {"com.zero.wagering", "com.zero.common.dataaccess"})
@EnableJpaRepositories(basePackages = {"com.zero.wagering", "com.zero.common.dataaccess"})
@EnableScheduling
@Import(MessagingAutoConfiguration.class)
public class WageringBootApplication {

    public static void main(String[] args) {
        SpringApplication.run(WageringBootApplication.class, args);
    }
}
