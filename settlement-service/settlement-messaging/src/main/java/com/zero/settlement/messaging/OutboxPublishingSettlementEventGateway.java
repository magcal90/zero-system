package com.zero.settlement.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.settlement.BetAdjustmentComputedData;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
import com.zero.settlement.dataaccess.OutboxEventEntity;
import com.zero.settlement.dataaccess.OutboxEventRepository;
import com.zero.settlement.domain.application.service.SettlementEventGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@Primary
class OutboxPublishingSettlementEventGateway implements SettlementEventGateway {

    private static final Logger LOGGER = LoggerFactory.getLogger(OutboxPublishingSettlementEventGateway.class);
    private static final String AGGREGATE_TYPE = "SETTLEMENT";

    private final OutboxEventRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final KafkaEventPublisher kafkaEventPublisher;

    OutboxPublishingSettlementEventGateway(OutboxEventRepository outboxRepository,
                                           ObjectMapper objectMapper,
                                           KafkaEventPublisher kafkaEventPublisher) {
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
        this.kafkaEventPublisher = kafkaEventPublisher;
    }

    @Override
    @Transactional
    public void publishBetSettled(EventEnvelope<BetSettledData> envelope) {
        persist(envelope, envelope.payload().betId(), KafkaTopics.SETTLEMENT_EVENTS);
        kafkaEventPublisher.publish(KafkaTopics.SETTLEMENT_EVENTS, envelope);
    }

    @Override
    @Transactional
    public void publishSettlementCompleted(EventEnvelope<SettlementCompletedData> envelope) {
        persist(envelope, envelope.payload().settlementId(), KafkaTopics.SETTLEMENT_EVENTS);
        kafkaEventPublisher.publish(KafkaTopics.SETTLEMENT_EVENTS, envelope);
    }

    @Override
    @Transactional
    public void publishBetAdjustmentComputed(EventEnvelope<BetAdjustmentComputedData> envelope) {
        persist(envelope, envelope.payload().betId(), KafkaTopics.SETTLEMENT_EVENTS);
        kafkaEventPublisher.publish(KafkaTopics.SETTLEMENT_EVENTS, envelope);
    }

    @Override
    @Transactional
    public void publishDividendDeclared(EventEnvelope<DividendDeclaredData> envelope) {
        persist(envelope, envelope.payload().poolId(), KafkaTopics.DIVIDEND_EVENTS);
        kafkaEventPublisher.publish(KafkaTopics.DIVIDEND_EVENTS, envelope);
    }

    private void persist(EventEnvelope<?> envelope, String aggregateId, String topic) {
        String id = aggregateId != null && !aggregateId.isBlank() ? aggregateId : envelope.eventId();
        try {
            OutboxEventEntity entity = new OutboxEventEntity();
            entity.setAggregateType(AGGREGATE_TYPE);
            entity.setAggregateId(id);
            entity.setEventType(envelope.eventType());
            entity.setTopic(topic);
            entity.setPayload(objectMapper.writeValueAsString(envelope));
            entity.setHeaders(objectMapper.writeValueAsString(headers(envelope)));
            entity.setCreatedAt(resolveCreatedAt(envelope));
            outboxRepository.save(entity);
        } catch (JsonProcessingException ex) {
            LOGGER.error("Failed to serialise settlement event {}", envelope.eventType(), ex);
            throw new IllegalStateException("Unable to serialise settlement event for outbox", ex);
        }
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
}
