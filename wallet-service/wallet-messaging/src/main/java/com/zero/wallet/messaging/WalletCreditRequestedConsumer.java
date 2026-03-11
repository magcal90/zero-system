package com.zero.wallet.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletCreditRequestedData;
import com.zero.wallet.domain.application.service.CreditWalletCommand;
import com.zero.wallet.domain.application.service.WalletApplicationService;
import com.zero.wallet.domain.application.service.WalletAccountMismatchException;
import com.zero.wallet.domain.application.service.WalletNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Consumes wallet credit requests emitted by settlement and triggers wallet payout commands.
 */
@Component
public class WalletCreditRequestedConsumer extends KafkaEventConsumer<WalletCreditRequestedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(WalletCreditRequestedConsumer.class);
    private static final Set<String> EVENT_TYPES = Set.of(
            "account.wallet.credit.requested.v1",
            "account.wallet.credit-requested.v1"
    );

    private final WalletApplicationService walletApplicationService;
    private final WalletCommandDeadLetterPublisher deadLetterPublisher;
    private final ProtobufEnvelopeMapper envelopeMapper;
    private final ObjectMapper objectMapper;

    public WalletCreditRequestedConsumer(WalletApplicationService walletApplicationService,
                                         ProtobufEnvelopeMapper envelopeMapper,
                                         ObjectMapper objectMapper,
                                         EnvelopeValidator envelopeValidator,
                                         PayloadValidator payloadValidator,
                                         WalletCommandDeadLetterPublisher deadLetterPublisher) {
        super(envelopeValidator, payloadValidator);
        this.walletApplicationService = walletApplicationService;
        this.envelopeMapper = envelopeMapper;
        this.objectMapper = objectMapper;
        this.deadLetterPublisher = deadLetterPublisher;
    }

    @KafkaListener(topics = KafkaTopics.WALLET_COMMANDS, groupId = "wallet-credit-requests")
    public void onMessage(@Payload byte[] payload) {
        try {
            EventEnvelope<WalletCreditRequestedData> envelope;
            if (looksLikeJson(payload)) {
                envelope = fromJson(payload);
            } else {
                com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
                String eventType = proto.getMetadata().getEventType();
                if (!EVENT_TYPES.contains(eventType)) {
                    LOGGER.debug("Ignoring wallet event type {}", eventType);
                    return;
                }
                envelope = envelopeMapper.fromProto(proto, WalletCreditRequestedData.class);
            }
            if (!EVENT_TYPES.contains(envelope.eventType())) {
                LOGGER.debug("Ignoring wallet event type {}", envelope.eventType());
                return;
            }
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize wallet credit request", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<WalletCreditRequestedData> envelope) {
        WalletCreditRequestedData payload = envelope.payload();
        CreditWalletCommand command = new CreditWalletCommand(
                payload.accountId(),
                payload.walletId(),
                payload.amount(),
                payload.referenceId(),
                payload.reason(),
                payload.currency(),
                resolveCorrelationId(envelope, payload)
        );
        try {
            walletApplicationService.credit(command);
        } catch (WalletAccountMismatchException | IllegalArgumentException ex) {
            LOGGER.info("Wallet credit failed validation for wallet {} and reference {}: {}", command.walletId(), command.referenceId(), ex.getMessage());
        } catch (WalletNotFoundException ex) {
            LOGGER.info("Wallet {} not found for credit reference {}", command.walletId(), command.referenceId());
        } catch (RuntimeException ex) {
            LOGGER.error("Wallet credit command failed unexpectedly for wallet {} ref {}", command.walletId(), command.referenceId(), ex);
            deadLetterPublisher.publish(envelope, "SYSTEM_ERROR", resolveIdempotencyKey(payload), ex);
        }
    }

    private String resolveCorrelationId(EventEnvelope<WalletCreditRequestedData> envelope,
                                        WalletCreditRequestedData payload) {
        return Optional.ofNullable(envelope.correlationId())
                .filter(id -> !id.isBlank())
                .orElseGet(() -> payload.correlationId() != null ? payload.correlationId() : payload.requestId());
    }

    private String resolveIdempotencyKey(WalletCreditRequestedData payload) {
        if (payload.requestId() != null && !payload.requestId().isBlank()) {
            return payload.requestId();
        }
        return payload.referenceId();
    }

    private boolean looksLikeJson(byte[] payload) {
        for (byte value : payload) {
            if (!Character.isWhitespace(value)) {
                return value == '{';
            }
        }
        return false;
    }

    private EventEnvelope<WalletCreditRequestedData> fromJson(byte[] payload) throws Exception {
        JsonNode root = unwrapConnectEnvelope(objectMapper.readTree(payload));
        WalletCreditRequestedData data = objectMapper.treeToValue(root.path("payload"), WalletCreditRequestedData.class);
        Instant occurredAt = parseInstant(root.path("occurredAt"),
                parseInstant(root.path("producedAt"), data.requestedAt()));
        String correlationId = text(root.path("correlationId"));
        if (correlationId == null) {
            correlationId = data.correlationId();
        }
        if (correlationId == null) {
            correlationId = data.requestId();
        }
        return EventEnvelope.<WalletCreditRequestedData>builder(
                        text(root.path("eventId"), UUID.randomUUID().toString()),
                        text(root.path("eventType"), EVENT_TYPES.iterator().next()),
                        text(root.path("eventVersion"), "v1"),
                        occurredAt,
                        text(root.path("source"), "settlement-service"),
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
