package com.zero.pool.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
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

import java.time.Instant;
import java.util.UUID;

@Component
class WalletDebitedConsumer extends KafkaEventConsumer<WalletDebitedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(WalletDebitedConsumer.class);
    private static final String EVENT_TYPE = "account.wallet.debited.v1";

    private final PendingBetRepository pendingBetRepository;
    private final PoolRegistrationCoordinator coordinator;
    private final ProtobufEnvelopeMapper envelopeMapper;
    private final ObjectMapper objectMapper;

    WalletDebitedConsumer(PendingBetRepository pendingBetRepository,
                          PoolRegistrationCoordinator coordinator,
                          ProtobufEnvelopeMapper envelopeMapper,
                          ObjectMapper objectMapper,
                          EnvelopeValidator envelopeValidator,
                          PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.pendingBetRepository = pendingBetRepository;
        this.coordinator = coordinator;
        this.envelopeMapper = envelopeMapper;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = KafkaTopics.WALLET_EVENTS, groupId = "pool-wallet-debited")
    public void onMessage(@Payload byte[] payload) {
        try {
            EventEnvelope<WalletDebitedData> envelope;
            if (looksLikeJson(payload)) {
                envelope = fromJson(payload);
            } else {
                com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
                String eventType = proto.getMetadata().getEventType();
                if (!EVENT_TYPE.equals(eventType)) {
                    LOGGER.debug("Ignoring wallet event {}", eventType);
                    return;
                }
                envelope = envelopeMapper.fromProto(proto, WalletDebitedData.class);
            }
            if (!EVENT_TYPE.equals(envelope.eventType())) {
                LOGGER.debug("Ignoring wallet event {}", envelope.eventType());
                return;
            }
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

    private boolean looksLikeJson(byte[] payload) {
        for (byte value : payload) {
            if (!Character.isWhitespace(value)) {
                return value == '{';
            }
        }
        return false;
    }

    private EventEnvelope<WalletDebitedData> fromJson(byte[] payload) throws Exception {
        JsonNode root = unwrapConnectEnvelope(objectMapper.readTree(payload));
        WalletDebitedData data = objectMapper.treeToValue(root.path("payload"), WalletDebitedData.class);
        Instant occurredAt = parseInstant(root.path("occurredAt"),
                parseInstant(root.path("producedAt"), data.debitedAt()));
        String correlationId = text(root.path("correlationId"));
        if (correlationId == null) {
            correlationId = data.referenceId();
        }
        return EventEnvelope.<WalletDebitedData>builder(
                        text(root.path("eventId"), UUID.randomUUID().toString()),
                        text(root.path("eventType"), EVENT_TYPE),
                        text(root.path("eventVersion"), "v1"),
                        occurredAt,
                        text(root.path("source"), "wallet-service"),
                        data)
                .correlationId(correlationId)
                .producedAt(parseInstant(root.path("producedAt"), occurredAt))
                .partitionKey(text(root.path("partitionKey"), correlationId))
                .build();
    }

    private JsonNode unwrapConnectEnvelope(JsonNode root) {
        JsonNode candidate = root.path("payload");
        if (root.has("schema") && candidate.isObject() && candidate.has("eventType")) {
            return candidate;
        }
        return root;
    }

    private Instant parseInstant(JsonNode node, Instant fallback) {
        if (node == null || node.isNull()) {
            return fallback;
        }
        if (node.isNumber()) {
            return Instant.ofEpochMilli(Math.round(node.asDouble() * 1000));
        }
        String value = text(node);
        if (value == null) {
            return fallback;
        }
        try {
            return Instant.parse(value);
        } catch (RuntimeException ex) {
            return Instant.ofEpochMilli(Math.round(Double.parseDouble(value) * 1000));
        }
    }

    private String text(JsonNode node) {
        return node == null || node.isNull() || node.asText().isBlank() ? null : node.asText();
    }

    private String text(JsonNode node, String fallback) {
        String value = text(node);
        return value != null ? value : fallback;
    }
}
