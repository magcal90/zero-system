package com.zero.orchestrator.messaging;

import org.apache.kafka.clients.consumer.ConsumerRecord;

public interface WorkflowEventDeadLetterPublisher {

    void publish(String rawMessage, ConsumerRecord<String, String> record, String errorReason, Throwable cause);
}
