package com.zero.pool.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.pool.domain.application.service.PendingBetRepository;
import com.zero.pool.domain.application.service.PoolRegistrationCoordinator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
class WalletDebitedConsumer extends KafkaEventConsumer<WalletDebitedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(WalletDebitedConsumer.class);
    private static final String EVENT_TYPE = "account.wallet.debited.v1";
    private static final String SCHEMA_REFERENCE = "events/account.wallet.debited.v1.json";

    private final PendingBetRepository pendingBetRepository;
    private final PoolRegistrationCoordinator coordinator;

    WalletDebitedConsumer(PendingBetRepository pendingBetRepository,
                          PoolRegistrationCoordinator coordinator,
                          EnvelopeValidator envelopeValidator,
                          PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.pendingBetRepository = pendingBetRepository;
        this.coordinator = coordinator;
    }

    @KafkaListener(topics = KafkaTopics.WALLET_EVENTS, groupId = "pool-wallet-debited")
    public void onMessage(@Payload EventEnvelope<WalletDebitedData> envelope) {
        if (!EVENT_TYPE.equals(envelope.eventType())) {
            LOGGER.debug("Ignoring wallet event {}", envelope.eventType());
            return;
        }
        consume(envelope, SCHEMA_REFERENCE);
    }

    @Override
    protected void handle(EventEnvelope<WalletDebitedData> envelope) {
        WalletDebitedData payload = envelope.payload();
        String betId = payload.referenceId();
        if (betId == null || betId.isBlank()) {
            LOGGER.warn("WalletDebited received without referenceId; ignoring");
            return;
        }
        pendingBetRepository.findByBetId(betId)
                .ifPresentOrElse(
                        betPlaced -> {
                            try {
                                coordinator.completeRegistration(betPlaced, payload);
                            } catch (IllegalStateException ex) {
                                LOGGER.warn("Failed to register bet {} into pool: {}", betId, ex.getMessage());
                            }
                        },
                        () -> LOGGER.warn("WalletDebited for bet {} but no pending wager found", betId)
                );
    }
}
