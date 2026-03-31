package com.zero.orchestrator.application.port.output;

import com.zero.orchestrator.domain.event.WorkflowDomainEvent;

import java.util.List;

public interface WorkflowEventPublisher {
    void publishAll(List<WorkflowDomainEvent> events);
}
