package com.zero.pool.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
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
import java.nio.charset.StandardCharsets;
@Component
class WalletDebitedConsumer extends KafkaEventConsumer<WalletDebitedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(WalletDebitedConsumer.class);
    private static final String EVENT_TYPE = "account.wallet.debited.v1";

    private final PendingBetRepository pendingBetRepository;
    private final PoolRegistrationCoordinator coordinator;
    private final JsonEventEnvelopeReader jsonEnvelopeReader;

    WalletDebitedConsumer(PendingBetRepository pendingBetRepository,
                          PoolRegistrationCoordinator coordinator,
                          JsonEventEnvelopeReader jsonEnvelopeReader,
                          EnvelopeValidator envelopeValidator,
                          PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.pendingBetRepository = pendingBetRepository;
        this.coordinator = coordinator;
        this.jsonEnvelopeReader = jsonEnvelopeReader;
    }

    @KafkaListener(topics = KafkaTopics.WALLET_EVENTS, groupId = "pool-wallet-debited")
    public void onMessage(@Payload String payload) {
        try {
            byte[] jsonBytes = payload.getBytes(StandardCharsets.UTF_8);
            String eventType = jsonEnvelopeReader.eventType(jsonBytes);
            if (!EVENT_TYPE.equals(eventType)) {
                LOGGER.debug("Ignoring wallet event {}", eventType);
                return;
            }
            EventEnvelope<WalletDebitedData> envelope = jsonEnvelopeReader.fromJson(jsonBytes, WalletDebitedData.class);
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize wallet debited event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<WalletDebitedData> envelope) {
        WalletDebitedData payload = envelope.payload();
        String referenceId = payload.referenceId();
        if (referenceId == null || referenceId.isBlank()) {
            LOGGER.warn("WalletDebited received without referenceId; ignoring");
            return;
        }
        pendingBetRepository.findByBetId(referenceId)
                .or(() -> pendingBetRepository.findByTicketId(referenceId))
                .ifPresentOrElse(
                        betPlaced -> {
                            try {
                                coordinator.completeRegistration(betPlaced, payload);
                            } catch (IllegalStateException ex) {
                                LOGGER.warn("Failed to register bet {} into pool: {}", betPlaced.betId(), ex.getMessage());
                            }
                        },
                        () -> LOGGER.warn("WalletDebited for reference {} but no pending wager found", referenceId)
                );
    }
}
