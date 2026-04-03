package com.zero.pool.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetCancelledData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.pool.domain.application.service.PendingBetRepository;
import com.zero.pool.domain.application.service.PoolRegistrationCoordinator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

/**
 * Kafka consumer handling pool registration commands.
 */
@Component
class PoolRegistrationConsumer extends KafkaEventConsumer<PoolRegistrationRequestedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(PoolRegistrationConsumer.class);
    private static final String EVENT_TYPE = "pool.register.requested.v1";

    private final PendingBetRepository pendingBetRepository;
    private final PoolRegistrationCoordinator coordinator;
    private final JsonEventEnvelopeReader jsonEnvelopeReader;

    PoolRegistrationConsumer(PendingBetRepository pendingBetRepository,
                             PoolRegistrationCoordinator coordinator,
                             JsonEventEnvelopeReader jsonEnvelopeReader,
                             EnvelopeValidator envelopeValidator,
                             PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.pendingBetRepository = pendingBetRepository;
        this.coordinator = coordinator;
        this.jsonEnvelopeReader = jsonEnvelopeReader;
    }

    @KafkaListener(topics = KafkaTopics.POOL_COMMANDS, groupId = "pool-register-requested")
    public void onMessage(@Payload String payload) {
        try {
            byte[] jsonBytes = payload.getBytes(StandardCharsets.UTF_8);
            String eventType = jsonEnvelopeReader.eventType(jsonBytes);
            if (!EVENT_TYPE.equals(eventType)) {
                LOGGER.debug("Ignoring pool event type {}", eventType);
                return;
            }
            EventEnvelope<PoolRegistrationRequestedData> envelope = jsonEnvelopeReader.fromJson(jsonBytes, PoolRegistrationRequestedData.class);
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize pool registration request", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<PoolRegistrationRequestedData> envelope) {
        PoolRegistrationRequestedData payload = envelope.payload();
        BetPlacedData betPlaced = pendingBetRepository.findByBetId(payload.betId())
                .orElseGet(() -> toBetPlaced(payload));
        coordinator.completeRegistration(betPlaced, envelope.correlationId());
    }

    private BetPlacedData toBetPlaced(PoolRegistrationRequestedData command) {
        return new BetPlacedData(
                command.ticketId(),
                command.betId(),
                command.accountId(),
                command.poolId(),
                firstSelection(command.selections()),
                command.totalStake(),
                command.currency(),
                command.channel(),
                "PENDING",
                command.requestedAt()
        );
    }

    private com.zero.common.domain.BetSelection firstSelection(List<com.zero.common.domain.BetSelection> selections) {
        if (selections == null || selections.isEmpty()) {
            throw new IllegalArgumentException("Pool registration command must contain at least one selection");
        }
        if (selections.size() > 1) {
            throw new IllegalArgumentException("Pool registration fallback supports exactly one selection");
        }
        return selections.getFirst();
    }
}

@Component
class BetCancelledConsumer extends KafkaEventConsumer<BetCancelledData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(BetCancelledConsumer.class);
    private static final String EVENT_TYPE = "betting.bet.cancelled.v1";
    private static final String TOPIC = KafkaTopics.POOL_EVENTS;

    private final PendingBetRepository pendingBetRepository;
    private final JsonEventEnvelopeReader jsonEnvelopeReader;

    BetCancelledConsumer(PendingBetRepository pendingBetRepository,
                         JsonEventEnvelopeReader jsonEnvelopeReader,
                         EnvelopeValidator envelopeValidator,
                         PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.pendingBetRepository = pendingBetRepository;
        this.jsonEnvelopeReader = jsonEnvelopeReader;
    }

    @KafkaListener(topics = TOPIC, groupId = "pool-bet-cancelled")
    public void onMessage(@Payload String payload) {
        try {
            byte[] jsonBytes = payload.getBytes(StandardCharsets.UTF_8);
            String eventType = jsonEnvelopeReader.eventType(jsonBytes);
            if (!EVENT_TYPE.equals(eventType)) {
                LOGGER.debug("Ignoring bet cancellation event {}", eventType);
                return;
            }
            EventEnvelope<BetCancelledData> envelope = jsonEnvelopeReader.fromJson(jsonBytes, BetCancelledData.class);
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize bet cancellation event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<BetCancelledData> envelope) {
        BetCancelledData payload = envelope.payload();
        String betId = payload.betId();
        if (betId == null || betId.isBlank()) {
            LOGGER.warn("Received BetCancelled event without betId");
            return;
        }
        pendingBetRepository.findByBetId(betId)
                .ifPresentOrElse(bet -> {
                    pendingBetRepository.delete(betId);
                    LOGGER.info("Cancelled pending bet {} for pool {}", betId, bet.poolId());
                }, () -> LOGGER.debug("No pending bet found for cancellation {}", betId));
    }
}
