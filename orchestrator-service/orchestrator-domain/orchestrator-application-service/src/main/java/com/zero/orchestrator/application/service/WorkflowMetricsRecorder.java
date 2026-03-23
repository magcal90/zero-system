package com.zero.orchestrator.application.service;

/**
 * Workflow metrics abstraction to keep core application logic decoupled from a specific metrics backend.
 */
public interface WorkflowMetricsRecorder {

    WorkflowMetricsRecorder NOOP = new WorkflowMetricsRecorder() {
        @Override
        public void recordCommand(String command, String outcome, String reason, long durationNanos) {
        }

        @Override
        public void recordPublishedEvent(String eventType) {
        }

        @Override
        public void recordInboundEvent(String topic, String eventType, String outcome) {
        }

        @Override
        public void recordDeadLetter(String topic, String reason) {
        }
    };

    void recordCommand(String command, String outcome, String reason, long durationNanos);

    void recordPublishedEvent(String eventType);

    void recordInboundEvent(String topic, String eventType, String outcome);

    void recordDeadLetter(String topic, String reason);
}
