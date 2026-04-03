package com.zero.orchestrator.application.config;

import com.zero.orchestrator.application.service.MicrometerWorkflowMetricsRecorder;
import com.zero.orchestrator.application.service.WorkflowMetricsRecorder;
import com.zero.orchestrator.application.service.WorkflowService;
import com.zero.orchestrator.application.port.output.WorkflowEventPublisher;
import com.zero.orchestrator.domain.spi.WorkflowRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkflowConfig {

    @Bean
    public WorkflowService workflowService(WorkflowRepository workflowRepository,
                                           WorkflowEventPublisher workflowEventPublisher,
                                           WorkflowMetricsRecorder workflowMetricsRecorder) {
        return new WorkflowService(workflowRepository, workflowEventPublisher, workflowMetricsRecorder);
    }

    @Bean
    public WorkflowMetricsRecorder workflowMetricsRecorder(MeterRegistry meterRegistry) {
        return new MicrometerWorkflowMetricsRecorder(meterRegistry);
    }
}
