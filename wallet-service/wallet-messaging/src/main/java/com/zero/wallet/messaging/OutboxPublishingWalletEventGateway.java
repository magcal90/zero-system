package com.zero.wallet.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.ReceivableCreatedData;
import com.zero.common.domain.events.wallet.ReceivableReducedData;
import com.zero.common.domain.events.wallet.ReceivableSettledData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.wallet.dataaccess.OutboxEventEntity;
import com.zero.wallet.dataaccess.OutboxEventRepository;
import com.zero.wallet.domain.application.service.WalletEventGateway;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Persists wallet domain events to the Debezium CDC outbox table.
 */
@Component
@Primary
public class OutboxPublishingWalletEventGateway implements WalletEventGateway {

    private static final String AGGREGATE_TYPE = "wallet";
    private static final String EVENT_TOPIC = KafkaTopics.WALLET_EVENTS;

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;

    public OutboxPublishingWalletEventGateway(OutboxEventRepository repository,
                                              ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void publishWalletDebited(EventEnvelope<WalletDebitedData> envelope) {
        persist(envelope, envelope.payload().walletId());
    }

    @Override
    @Transactional
    public void publishWalletCredited(EventEnvelope<WalletCreditedData> envelope) {
        persist(envelope, envelope.payload().walletId());
    }

    @Override
    @Transactional
    public void publishWalletRefunded(EventEnvelope<WalletRefundedData> envelope) {
        persist(envelope, envelope.payload().walletId());
    }

    @Override
    @Transactional
    public void publishWalletDebitFailed(EventEnvelope<WalletDebitFailedData> envelope) {
        persist(envelope, envelope.payload().walletId());
    }

    @Override
    @Transactional
    public void publishReceivableCreated(EventEnvelope<ReceivableCreatedData> envelope) {
        persist(envelope, envelope.payload().walletId());
    }

    @Override
    @Transactional
    public void publishReceivableReduced(EventEnvelope<ReceivableReducedData> envelope) {
        persist(envelope, envelope.payload().walletId());
    }

    @Override
    @Transactional
    public void publishReceivableSettled(EventEnvelope<ReceivableSettledData> envelope) {
        persist(envelope, envelope.payload().walletId());
    }

    private void persist(EventEnvelope<?> envelope, String aggregateId) {
        OutboxEventEntity entity = new OutboxEventEntity();
        entity.setAggregateType(AGGREGATE_TYPE);
        entity.setAggregateId(aggregateId);
        entity.setEventType(envelope.eventType());
        entity.setTopic(EVENT_TOPIC);
        entity.setPayload(toJson(envelope));
        entity.setHeaders(toJson(headers(envelope)));
        entity.setCreatedAt(resolveCreatedAt(envelope));
        repository.save(entity);
    }

    private Instant resolveCreatedAt(EventEnvelope<?> envelope) {
        return envelope.producedAt() != null ? envelope.producedAt() : envelope.occurredAt();
    }

    private Map<String, Object> headers(EventEnvelope<?> envelope) {
        Map<String, Object> headers = new LinkedHashMap<>();
        headers.put("eventId", envelope.eventId());
        headers.put("correlationId", envelope.correlationId());
        headers.put("causationId", envelope.causationId().orElse(null));
        headers.put("tenantId", envelope.tenantId().orElse(null));
        headers.put("partitionKey", envelope.partitionKey().orElse(null));
        headers.put("schemaRef", envelope.schemaRef().orElse(null));
        headers.put("schemaVersion", envelope.schemaVersion().orElse(null));
        if (!envelope.metadata().isEmpty()) {
            headers.put("metadata", envelope.metadata());
        }
        return headers;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize wallet outbox payload", ex);
        }
    }
}
