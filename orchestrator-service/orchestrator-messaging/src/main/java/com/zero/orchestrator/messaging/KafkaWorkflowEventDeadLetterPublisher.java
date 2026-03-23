package com.zero.orchestrator.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class KafkaWorkflowEventDeadLetterPublisher implements WorkflowEventDeadLetterPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaWorkflowEventDeadLetterPublisher.class);

    private final KafkaTemplate<String, byte[]> kafkaTemplate;

    public KafkaWorkflowEventDeadLetterPublisher(KafkaTemplate<String, byte[]> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void publish(String rawMessage, ConsumerRecord<String, String> record, String errorReason, Throwable cause) {
        try {
            byte[] payload = rawMessage == null ? new byte[0] : rawMessage.getBytes(StandardCharsets.UTF_8);
            String key = safe(record == null ? null : record.key(), "unknown");
            ProducerRecord<String, byte[]> deadLetter = new ProducerRecord<>(
                    KafkaTopics.ORCHESTRATOR_EVENT_DLQ,
                    key,
                    payload
            );
            deadLetter.headers().add(new RecordHeader("x-error", safe(errorReason, "UNKNOWN").getBytes(StandardCharsets.UTF_8)));
            deadLetter.headers().add(new RecordHeader("x-retries", "0".getBytes(StandardCharsets.UTF_8)));
            if (record != null) {
                deadLetter.headers().add(new RecordHeader("x-source-topic", safe(record.topic(), "unknown").getBytes(StandardCharsets.UTF_8)));
                deadLetter.headers().add(new RecordHeader("x-source-partition", Integer.toString(record.partition()).getBytes(StandardCharsets.UTF_8)));
                deadLetter.headers().add(new RecordHeader("x-source-offset", Long.toString(record.offset()).getBytes(StandardCharsets.UTF_8)));
            }
            if (cause != null) {
                deadLetter.headers().add(new RecordHeader("x-exception-type", cause.getClass().getName().getBytes(StandardCharsets.UTF_8)));
                deadLetter.headers().add(new RecordHeader("x-exception-message", safe(cause.getMessage(), "").getBytes(StandardCharsets.UTF_8)));
            }
            kafkaTemplate.send(deadLetter);
        } catch (Exception publishError) {
            String topic = record == null ? "unknown" : safe(record.topic(), "unknown");
            log.error("Failed to publish orchestrator event to DLQ from topic {}", topic, publishError);
        }
    }

    private String safe(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value;
    }
}
