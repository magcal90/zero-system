package com.zero.orchestrator.boot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.zero.orchestrator")
@EnableScheduling
@EnableJpaRepositories(basePackages = {
        "com.zero.orchestrator.dataaccess.workflow.repository",
        "com.zero.common.dataaccess.outbox"
})
@EntityScan(basePackages = {
        "com.zero.orchestrator.dataaccess.workflow.entity",
        "com.zero.common.dataaccess.outbox"
})
public class OrchestratorBootApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrchestratorBootApplication.class, args);
    }
}
