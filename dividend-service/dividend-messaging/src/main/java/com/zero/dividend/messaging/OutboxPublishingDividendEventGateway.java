package com.zero.dividend.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.dataaccess.outbox.OutboxMessageEntity;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.dividend.domain.application.service.DividendEventGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Primary
class OutboxPublishingDividendEventGateway implements DividendEventGateway {

    private static final Logger LOGGER = LoggerFactory.getLogger(OutboxPublishingDividendEventGateway.class);
    private static final String AGGREGATE_TYPE = "POOL";

    private final OutboxMessageRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final KafkaDividendEventGateway delegate;

    OutboxPublishingDividendEventGateway(OutboxMessageRepository outboxRepository,
                                         ObjectMapper objectMapper,
                                         KafkaDividendEventGateway delegate) {
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public void publishDividendDeclared(EventEnvelope<DividendDeclaredData> envelope) {
        persist(envelope);
        delegate.publishDividendDeclared(envelope);
    }

    private void persist(EventEnvelope<DividendDeclaredData> envelope) {
        try {
            OutboxMessageEntity entity = new OutboxMessageEntity();
            entity.setAggregateType(AGGREGATE_TYPE);
            entity.setAggregateId(envelope.payload().poolId());
            entity.setEventType(envelope.eventType());
            entity.setPayload(objectMapper.writeValueAsString(envelope));
            outboxRepository.save(entity);
        } catch (JsonProcessingException ex) {
            LOGGER.error("Failed to serialize dividend event {}", envelope.eventType(), ex);
            throw new IllegalStateException("Unable to serialise dividend event for outbox", ex);
        }
    }
}
