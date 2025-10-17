package com.zero.wallet.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.dataaccess.outbox.OutboxMessageEntity;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.wallet.domain.application.service.WalletEventGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists wallet domain events to the shared outbox before delegating to the Kafka publisher.
 */
@Component
@Primary
public class OutboxPublishingWalletEventGateway implements WalletEventGateway {

    private static final Logger LOGGER = LoggerFactory.getLogger(OutboxPublishingWalletEventGateway.class);
    private static final String AGGREGATE_TYPE = "WALLET";

    private final OutboxMessageRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final KafkaWalletEventGateway delegate;

    public OutboxPublishingWalletEventGateway(OutboxMessageRepository outboxRepository,
                                              ObjectMapper objectMapper,
                                              KafkaWalletEventGateway delegate) {
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public void publishWalletDebited(EventEnvelope<WalletDebitedData> envelope) {
        persist(envelope, envelope.payload().walletId());
        delegate.publishWalletDebited(envelope);
    }

    @Override
    @Transactional
    public void publishWalletCredited(EventEnvelope<WalletCreditedData> envelope) {
        persist(envelope, envelope.payload().walletId());
        delegate.publishWalletCredited(envelope);
    }

    @Override
    @Transactional
    public void publishWalletRefunded(EventEnvelope<WalletRefundedData> envelope) {
        persist(envelope, envelope.payload().walletId());
        delegate.publishWalletRefunded(envelope);
    }

    @Override
    @Transactional
    public void publishWalletDebitFailed(EventEnvelope<WalletDebitFailedData> envelope) {
        persist(envelope, envelope.payload().walletId());
        delegate.publishWalletDebitFailed(envelope);
    }

    private void persist(EventEnvelope<?> envelope, String aggregateId) {
        try {
            OutboxMessageEntity entity = new OutboxMessageEntity();
            entity.setAggregateType(AGGREGATE_TYPE);
            entity.setAggregateId(aggregateId);
            entity.setEventType(envelope.eventType());
            entity.setPayload(objectMapper.writeValueAsString(envelope));
            outboxRepository.save(entity);
        } catch (JsonProcessingException ex) {
            LOGGER.error("Failed to serialize event envelope {}", envelope.eventType(), ex);
            throw new IllegalStateException("Unable to serialise wallet event for outbox", ex);
        }
    }
}
