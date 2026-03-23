package com.zero.orchestrator.application.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

import java.time.Duration;
import java.util.Objects;

/**
 * Micrometer-backed recorder for orchestrator workflow metrics.
 */
public class MicrometerWorkflowMetricsRecorder implements WorkflowMetricsRecorder {

    private final MeterRegistry registry;

    public MicrometerWorkflowMetricsRecorder(MeterRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry must not be null");
    }

    @Override
    public void recordCommand(String command, String outcome, String reason, long durationNanos) {
        Counter.builder("orchestrator.workflow.command.count")
                .tag("command", safe(command))
                .tag("outcome", safe(outcome))
                .tag("reason", safe(reason))
                .register(registry)
                .increment();

        if (durationNanos > 0) {
            Timer.builder("orchestrator.workflow.command.latency")
                    .tag("command", safe(command))
                    .tag("outcome", safe(outcome))
                    .tag("reason", safe(reason))
                    .register(registry)
                    .record(Duration.ofNanos(durationNanos));
        }
    }

    @Override
    public void recordPublishedEvent(String eventType) {
        Counter.builder("orchestrator.workflow.event.published.count")
                .tag("eventType", safe(eventType))
                .register(registry)
                .increment();
    }

    @Override
    public void recordInboundEvent(String topic, String eventType, String outcome) {
        Counter.builder("orchestrator.workflow.event.consumed.count")
                .tag("topic", safe(topic))
                .tag("eventType", safe(eventType))
                .tag("outcome", safe(outcome))
                .register(registry)
                .increment();
    }

    @Override
    public void recordDeadLetter(String topic, String reason) {
        Counter.builder("orchestrator.workflow.event.deadletter.count")
                .tag("topic", safe(topic))
                .tag("reason", safe(reason))
                .register(registry)
                .increment();
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "UNKNOWN" : value;
    }
}
