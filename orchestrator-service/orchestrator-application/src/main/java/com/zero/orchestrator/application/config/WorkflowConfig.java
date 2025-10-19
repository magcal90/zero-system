package com.zero.orchestrator.application.config;

import com.zero.orchestrator.application.service.WorkflowService;
import com.zero.orchestrator.application.port.out.WorkflowEventPublisher;
import com.zero.orchestrator.domain.spi.WorkflowRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkflowConfig {

    @Bean
    public WorkflowService workflowService(WorkflowRepository workflowRepository,
                                           WorkflowEventPublisher workflowEventPublisher) {
        return new WorkflowService(workflowRepository, workflowEventPublisher);
    }
}
