package com.zero.pool.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.ProtobufEventMapper;
import com.zero.common.dataaccess.outbox.OutboxMessageEntity;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.dataaccess.outbox.OutboxMessageStatus;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.infrastructure.outbox.OutboxProperties;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentCaptor.forClass;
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
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        publisher = new PoolOutboxPublisher(repository, kafkaTemplate, new ProtobufEventMapper(), objectMapper, properties);
    }

    @Test
    void publishesMessagesFromOutbox() throws Exception {
        BetRegisteredData payload = new BetRegisteredData(
                "bet-1",
                "ticket-1",
                "pool-1",
                "acct-1",
                BigDecimal.valueOf(12),
                1,
                BigDecimal.valueOf(120),
                BigDecimal.valueOf(12),
                "HKD",
                Instant.parse("2025-01-01T00:00:00Z")
        );
        EventEnvelope<BetRegisteredData> envelope = new EventEnvelope<>(
                "evt-1",
                "betting.bet.registered.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:00Z"),
                "bet-1",
                "pool-service",
                payload
        );

        OutboxMessageEntity entity = new OutboxMessageEntity();
        entity.setAggregateType(KafkaTopics.POOL_EVENTS);
        entity.setAggregateId("pool-1");
        entity.setEventType(envelope.eventType());
        entity.setPayload(toJson(envelope));

        when(repository.findTop100ByStatusOrderByCreatedAtAsc(OutboxMessageStatus.NEW)).thenReturn(List.of(entity));
        CompletableFuture<SendResult<String, byte[]>> future = CompletableFuture.completedFuture(
                new SendResult<>(new ProducerRecord<>(KafkaTopics.POOL_EVENTS, envelope.eventId(), new byte[0]), null)
        );
        when(kafkaTemplate.send(eq(KafkaTopics.POOL_EVENTS), eq(envelope.eventId()), any(byte[].class))).thenReturn(future);

        publisher.publishPendingMessages();

        verify(kafkaTemplate).send(eq(KafkaTopics.POOL_EVENTS), eq(envelope.eventId()), any(byte[].class));
        verify(repository).updateStatus(eq(entity.getId()), eq(OutboxMessageStatus.PUBLISHED), any(Instant.class));
    }

    @Test
    void routesUnknownEventsToDlq() throws Exception {
        OutboxMessageEntity entity = new OutboxMessageEntity();
        entity.setAggregateType(KafkaTopics.POOL_EVENTS);
        entity.setAggregateId("pool-unknown");
        entity.setEventType("unknown.event");
        entity.setPayload(unknownEventJson());

        when(repository.findTop100ByStatusOrderByCreatedAtAsc(OutboxMessageStatus.NEW)).thenReturn(List.of(entity));
        CompletableFuture<SendResult<String, byte[]>> future = CompletableFuture.completedFuture(
                new SendResult<>(new ProducerRecord<>(KafkaTopics.POOL_EVENTS + ".dlq", "pool-unknown", new byte[0]), null)
        );
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenReturn(future);

        publisher.publishPendingMessages();

        var captor = forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(captor.capture());
        @SuppressWarnings("unchecked")
        ProducerRecord<String, byte[]> record = captor.getValue();
        assertThat(record.topic()).isEqualTo(KafkaTopics.POOL_EVENTS + ".dlq");
        assertThat(record.key()).isEqualTo("pool-unknown");
        verify(repository).updateStatus(eq(entity.getId()), eq(OutboxMessageStatus.FAILED), any(Instant.class));
    }

    @Test
    void stillDeserializesLegacyTimestampField() throws Exception {
        BetRegisteredData payload = new BetRegisteredData(
                "bet-legacy",
                "ticket-legacy",
                "pool-legacy",
                "acct-legacy",
                BigDecimal.valueOf(10),
                1,
                BigDecimal.valueOf(200),
                BigDecimal.valueOf(50),
                "HKD",
                Instant.parse("2025-01-05T00:00:00Z")
        );
        EventEnvelope<BetRegisteredData> envelope = new EventEnvelope<>(
                "evt-legacy",
                "betting.bet.registered.v1",
                "v1",
                payload.registeredAt(),
                "bet-legacy",
                "pool-service",
                payload
        );

        OutboxMessageEntity entity = new OutboxMessageEntity();
        entity.setAggregateType(KafkaTopics.POOL_EVENTS);
        entity.setAggregateId("bet-legacy");
        entity.setEventType(envelope.eventType());
        entity.setPayload(legacyJson(envelope));

        when(repository.findTop100ByStatusOrderByCreatedAtAsc(OutboxMessageStatus.NEW)).thenReturn(List.of(entity));
        CompletableFuture<SendResult<String, byte[]>> future = CompletableFuture.completedFuture(
                new SendResult<>(new ProducerRecord<>(KafkaTopics.POOL_EVENTS, envelope.eventId(), new byte[0]), null)
        );
        when(kafkaTemplate.send(eq(KafkaTopics.POOL_EVENTS), eq(envelope.eventId()), any(byte[].class))).thenReturn(future);

        publisher.publishPendingMessages();

        verify(kafkaTemplate).send(eq(KafkaTopics.POOL_EVENTS), eq(envelope.eventId()), any(byte[].class));
        verify(repository).updateStatus(eq(entity.getId()), eq(OutboxMessageStatus.PUBLISHED), any(Instant.class));
    }

    private String toJson(EventEnvelope<?> envelope) throws Exception {
        Map<String, Object> map = new HashMap<>();
        map.put("eventId", envelope.eventId());
        map.put("eventType", envelope.eventType());
        map.put("eventVersion", envelope.eventVersion());
        map.put("occurredAt", envelope.occurredAt().toString());
        map.put("correlationId", envelope.correlationId());
        map.put("source", envelope.source());
        map.put("payload", envelope.payload());
        return objectMapper.writeValueAsString(map);
    }

    private String legacyJson(EventEnvelope<?> envelope) throws Exception {
        Map<String, Object> map = new HashMap<>();
        map.put("eventId", envelope.eventId());
        map.put("eventType", envelope.eventType());
        map.put("eventVersion", envelope.eventVersion());
        map.put("timestamp", envelope.occurredAt().toString());
        map.put("correlationId", envelope.correlationId());
        map.put("source", envelope.source());
        map.put("payload", envelope.payload());
        return objectMapper.writeValueAsString(map);
    }

    private String unknownEventJson() throws Exception {
        Map<String, Object> json = new HashMap<>();
        json.put("eventId", "evt-unknown");
        json.put("eventType", "unknown.event");
        json.put("eventVersion", "v1");
        json.put("occurredAt", "2025-01-01T00:00:00Z");
        json.put("correlationId", "bet-unknown");
        json.put("source", "pool-service");
        json.put("payload", Map.of());
        return objectMapper.writeValueAsString(json);
    }
}
