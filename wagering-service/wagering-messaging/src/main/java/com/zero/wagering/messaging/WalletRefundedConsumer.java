package com.zero.wagering.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.wagering.domain.application.service.BetPlacementSaga;
import com.zero.wagering.domain.application.service.BetPlacementSagaRepository;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Component
class WalletRefundedConsumer extends KafkaEventConsumer<WalletRefundedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(WalletRefundedConsumer.class);
    private static final String EVENT_TYPE = "account.wallet.refunded.v1";

    private final BetPlacementSagaRepository sagaRepository;
    private final PlaceBetApplicationService placeBetApplicationService;
    private final ProtobufEnvelopeMapper envelopeMapper;
    private final ObjectMapper objectMapper;

    WalletRefundedConsumer(BetPlacementSagaRepository sagaRepository,
                           PlaceBetApplicationService placeBetApplicationService,
                           ProtobufEnvelopeMapper envelopeMapper,
                           ObjectMapper objectMapper,
                           EnvelopeValidator envelopeValidator,
                           PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.sagaRepository = sagaRepository;
        this.placeBetApplicationService = placeBetApplicationService;
        this.envelopeMapper = envelopeMapper;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = KafkaTopics.WALLET_EVENTS, groupId = "wagering-wallet-refunded")
    public void onMessage(@Payload byte[] payload) {
        try {
            EventEnvelope<WalletRefundedData> envelope;
            if (looksLikeJson(payload)) {
                envelope = fromJson(payload);
            } else {
                com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
                String eventType = proto.getMetadata().getEventType();
                if (!EVENT_TYPE.equals(eventType)) {
                    LOGGER.debug("Ignoring wallet event type {}", eventType);
                    return;
                }
                envelope = envelopeMapper.fromProto(proto, WalletRefundedData.class);
            }
            if (!EVENT_TYPE.equals(envelope.eventType())) {
                LOGGER.debug("Ignoring wallet event type {}", envelope.eventType());
                return;
            }
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize wallet refunded event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<WalletRefundedData> envelope) {
        WalletRefundedData payload = envelope.payload();
        String ticketId = payload.referenceId();
        if (ticketId == null || ticketId.isBlank()) {
            LOGGER.warn("Wallet refund missing referenceId; skipping");
            return;
        }
        Optional<BetPlacementSaga> saga = sagaRepository.findByTicketId(ticketId);
        if (saga.isEmpty()) {
            LOGGER.warn("No saga found for wallet refund ticketId={}", ticketId);
            return;
        }
        placeBetApplicationService.finalizeAfterWalletRefund(saga.get(), payload, envelope.timestamp());
    }

    private boolean looksLikeJson(byte[] payload) {
        for (byte value : payload) {
            if (!Character.isWhitespace(value)) {
                return value == '{';
            }
        }
        return false;
    }

    private EventEnvelope<WalletRefundedData> fromJson(byte[] payload) throws Exception {
        JsonNode root = unwrapConnectEnvelope(objectMapper.readTree(payload));
        WalletRefundedData data = objectMapper.treeToValue(root.path("payload"), WalletRefundedData.class);
        Instant occurredAt = parseInstant(root.path("occurredAt"),
                parseInstant(root.path("producedAt"), data.refundedAt()));
        String correlationId = text(root.path("correlationId"));
        if (correlationId == null) {
            correlationId = data.referenceId();
        }
        return EventEnvelope.<WalletRefundedData>builder(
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
