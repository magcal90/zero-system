package com.zero.orchestrator.application;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.zero.orchestrator")
@EnableJpaRepositories(basePackages = "com.zero.orchestrator.dataaccess.workflow.repository")
@EntityScan(basePackages = "com.zero.orchestrator.dataaccess.workflow.entity")
public class OrchestratorServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrchestratorServiceApplication.class, args);
    }
}
