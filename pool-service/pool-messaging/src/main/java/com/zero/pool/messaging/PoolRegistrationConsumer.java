package com.zero.pool.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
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
    private final ProtobufEnvelopeMapper envelopeMapper;

    PoolRegistrationConsumer(PendingBetRepository pendingBetRepository,
                             PoolRegistrationCoordinator coordinator,
                             ProtobufEnvelopeMapper envelopeMapper,
                             EnvelopeValidator envelopeValidator,
                             PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.pendingBetRepository = pendingBetRepository;
        this.coordinator = coordinator;
        this.envelopeMapper = envelopeMapper;
    }

    @KafkaListener(topics = KafkaTopics.POOL_COMMANDS, groupId = "pool-register-requested")
    public void onMessage(@Payload byte[] payload) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
            String eventType = proto.getMetadata().getEventType();
            if (!EVENT_TYPE.equals(eventType)) {
                LOGGER.debug("Ignoring pool event type {}", eventType);
                return;
            }
            EventEnvelope<PoolRegistrationRequestedData> envelope =
                    envelopeMapper.fromProto(proto, PoolRegistrationRequestedData.class);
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
        coordinator.completeRegistration(betPlaced);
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
    private static final String TOPIC = "bet.cancelled";

    private final PendingBetRepository pendingBetRepository;
    private final ProtobufEnvelopeMapper envelopeMapper;

    BetCancelledConsumer(PendingBetRepository pendingBetRepository,
                         ProtobufEnvelopeMapper envelopeMapper,
                         EnvelopeValidator envelopeValidator,
                         PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.pendingBetRepository = pendingBetRepository;
        this.envelopeMapper = envelopeMapper;
    }

    @KafkaListener(topics = TOPIC, groupId = "pool-bet-cancelled")
    public void onMessage(@Payload byte[] payload) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
            String eventType = proto.getMetadata().getEventType();
            if (!EVENT_TYPE.equals(eventType)) {
                LOGGER.debug("Ignoring bet cancellation event {}", eventType);
                return;
            }
            EventEnvelope<BetCancelledData> envelope = envelopeMapper.fromProto(proto, BetCancelledData.class);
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
