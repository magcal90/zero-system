package com.zero.pool.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.ProtobufEventMapper;
import com.zero.common.dataaccess.outbox.OutboxMessageEntity;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.dataaccess.outbox.OutboxMessageStatus;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolUpdatedData;
import com.zero.infrastructure.outbox.OutboxProperties;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.util.concurrent.SettableListenableFuture;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PoolOutboxPublisherTest {

    private OutboxMessageRepository repository;
    private KafkaTemplate<String, byte[]> kafkaTemplate;
    private OutboxProperties properties;
    private ObjectMapper objectMapper;
    private PoolOutboxPublisher publisher;

    @BeforeEach
    void setUp() {
        repository = mock(OutboxMessageRepository.class);
        kafkaTemplate = mock(KafkaTemplate.class);
        properties = new OutboxProperties();
        properties.setEnabled(true);
        properties.setBatchSize(10);
        properties.setPollInterval(java.time.Duration.ofSeconds(5));
        objectMapper = new ObjectMapper();
        publisher = new PoolOutboxPublisher(repository, kafkaTemplate, new ProtobufEventMapper(), objectMapper, properties);
    }

    @Test
    void publishesMessagesFromOutbox() throws Exception {
        EventEnvelope<PoolUpdatedData> envelope = new EventEnvelope<>(
                "evt-1",
                "pool.updated.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:00Z"),
                "pool-1",
                "pool-service",
                new PoolUpdatedData(
                        "pool-1",
                        "WIN",
                        BigDecimal.TEN,
                        Map.of("1", BigDecimal.TEN),
                        Instant.parse("2025-01-01T00:00:00Z")
                )
        );

        OutboxMessageEntity entity = new OutboxMessageEntity();
        entity.setAggregateType(KafkaTopics.POOL_EVENTS);
        entity.setAggregateId("pool-1");
        entity.setEventType(envelope.eventType());
        entity.setPayload(objectMapper.writeValueAsString(envelope));

        when(repository.findTop100ByStatusOrderByCreatedAtAsc(OutboxMessageStatus.NEW)).thenReturn(List.of(entity));
        SettableListenableFuture<SendResult<String, byte[]>> future = new SettableListenableFuture<>();
        future.set(new SendResult<>(new ProducerRecord<>(KafkaTopics.POOL_EVENTS, envelope.eventId(), new byte[0]), null));
        when(kafkaTemplate.send(eq(KafkaTopics.POOL_EVENTS), eq(envelope.eventId()), any(byte[].class))).thenReturn(future);

        publisher.publishPendingMessages();

        verify(kafkaTemplate).send(eq(KafkaTopics.POOL_EVENTS), eq(envelope.eventId()), any(byte[].class));
        verify(repository).updateStatus(eq(entity.getId()), eq(OutboxMessageStatus.PUBLISHED), any(Instant.class));
    }

    @Test
    void routesUnknownEventsToDlq() {
        OutboxMessageEntity entity = new OutboxMessageEntity();
        entity.setAggregateType(KafkaTopics.POOL_EVENTS);
        entity.setAggregateId("pool-unknown");
        entity.setEventType("unknown.event");
        entity.setPayload("{}\n");

        when(repository.findTop100ByStatusOrderByCreatedAtAsc(OutboxMessageStatus.NEW)).thenReturn(List.of(entity));
        SettableListenableFuture<SendResult<String, byte[]>> future = new SettableListenableFuture<>();
        future.set(new SendResult<>(new ProducerRecord<>(KafkaTopics.POOL_EVENTS + ".dlq", "pool-unknown", new byte[0]), null));
        when(kafkaTemplate.send(eq(KafkaTopics.POOL_EVENTS + ".dlq"), eq("pool-unknown"), any(byte[].class))).thenReturn(future);

        publisher.publishPendingMessages();

        verify(kafkaTemplate).send(eq(KafkaTopics.POOL_EVENTS + ".dlq"), eq("pool-unknown"), any(byte[].class));
        verify(repository).updateStatus(eq(entity.getId()), eq(OutboxMessageStatus.FAILED), any(Instant.class));
    }
}
