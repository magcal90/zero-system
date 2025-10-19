package com.zero.settlement.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.dataaccess.outbox.OutboxMessageEntity;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
import com.zero.settlement.domain.application.service.SettlementEventGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Primary
class OutboxPublishingSettlementEventGateway implements SettlementEventGateway {

    private static final Logger LOGGER = LoggerFactory.getLogger(OutboxPublishingSettlementEventGateway.class);
    private static final String AGGREGATE_TYPE = "SETTLEMENT";

    private final OutboxMessageRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final KafkaSettlementEventGateway delegate;

    OutboxPublishingSettlementEventGateway(OutboxMessageRepository outboxRepository,
                                           ObjectMapper objectMapper,
                                           KafkaSettlementEventGateway delegate) {
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public void publishBetSettled(EventEnvelope<BetSettledData> envelope) {
        persist(envelope, envelope.payload().betId());
        delegate.publishBetSettled(envelope);
    }

    @Override
    @Transactional
    public void publishSettlementCompleted(EventEnvelope<SettlementCompletedData> envelope) {
        persist(envelope, envelope.payload().settlementId());
        delegate.publishSettlementCompleted(envelope);
    }

    @Override
    @Transactional
    public void publishDividendDeclared(EventEnvelope<DividendDeclaredData> envelope) {
        persist(envelope, envelope.payload().poolId());
        delegate.publishDividendDeclared(envelope);
    }

    private void persist(EventEnvelope<?> envelope, String aggregateId) {
        String id = aggregateId != null && !aggregateId.isBlank() ? aggregateId : envelope.eventId();
        try {
            OutboxMessageEntity entity = new OutboxMessageEntity();
            entity.setAggregateType(AGGREGATE_TYPE);
            entity.setAggregateId(id);
            entity.setEventType(envelope.eventType());
            entity.setPayload(objectMapper.writeValueAsString(envelope));
            outboxRepository.save(entity);
        } catch (JsonProcessingException ex) {
            LOGGER.error("Failed to serialise settlement event {}", envelope.eventType(), ex);
            throw new IllegalStateException("Unable to serialise settlement event for outbox", ex);
        }
    }
}
