package com.zero.wallet.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.google.protobuf.Empty;
import com.google.protobuf.Message;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.ProtobufEventMapper;
import com.zero.common.dataaccess.outbox.OutboxMessageEntity;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.dataaccess.outbox.OutboxMessageStatus;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.infrastructure.outbox.OutboxProperties;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WalletOutboxPublisherTest {

    private OutboxMessageRepository repository;
    private KafkaTemplate<String, byte[]> kafkaTemplate;
    private OutboxProperties properties;
    private ObjectMapper objectMapper;
    private WalletOutboxPublisher publisher;

    @BeforeEach
    void setUp() {
        repository = mock(OutboxMessageRepository.class);
        kafkaTemplate = mock(KafkaTemplate.class);
        properties = new OutboxProperties();
        properties.setEnabled(true);
        properties.setBatchSize(10);
        properties.setPollInterval(java.time.Duration.ofSeconds(5));
        objectMapper = new ObjectMapper();
        objectMapper.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
        objectMapper.configure(com.fasterxml.jackson.databind.SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.configure(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        publisher = new WalletOutboxPublisher(repository, kafkaTemplate, new TestProtobufEventMapper(), objectMapper, properties);
    }

    @Test
    void publishesOutboxMessageToKafka() throws Exception {
        WalletDebitedData payload = new WalletDebitedData(
                "wallet-1",
                "acct-1",
                "txn-1",
                BigDecimal.TEN,
                BigDecimal.valueOf(90),
                "HKD",
                "bet-1",
                Instant.parse("2025-01-01T00:00:00Z")
        );
        EventEnvelope<WalletDebitedData> envelope = new EventEnvelope<>(
                "evt-1",
                "account.wallet.debited.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:00Z"),
                "corr-1",
                "wallet-service",
                payload
        );
        OutboxMessageEntity entity = new OutboxMessageEntity();
        entity.setAggregateType(KafkaTopics.WALLET_EVENTS);
        entity.setAggregateId("wallet-1");
        entity.setEventType(envelope.eventType());
        entity.setPayload(objectMapper.writeValueAsString(envelope));

        when(repository.findTop100ByStatusOrderByCreatedAtAsc(OutboxMessageStatus.NEW)).thenReturn(List.of(entity));
        CompletableFuture<SendResult<String, byte[]>> future = new CompletableFuture<>();
        future.complete(new SendResult<>(new ProducerRecord<>(KafkaTopics.WALLET_EVENTS, envelope.eventId(), new byte[0]), null));
        when(kafkaTemplate.send(eq(KafkaTopics.WALLET_EVENTS), eq(envelope.eventId()), any(byte[].class))).thenReturn(future);

        publisher.publishPending();

        verify(kafkaTemplate).send(eq(KafkaTopics.WALLET_EVENTS), eq(envelope.eventId()), any(byte[].class));
        verify(repository).updateStatus(eq(entity.getId()), eq(OutboxMessageStatus.PUBLISHED), any(Instant.class));
    }

    private static final class TestProtobufEventMapper extends ProtobufEventMapper {
        @Override
        public Message toMessage(EventEnvelope<?> envelope) {
            return Empty.getDefaultInstance();
        }
    }
}
