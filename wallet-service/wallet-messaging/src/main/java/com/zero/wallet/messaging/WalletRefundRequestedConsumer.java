package com.zero.wallet.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.wallet.domain.application.service.RefundWalletCommand;
import com.zero.wallet.domain.application.service.WalletApplicationService;
import com.zero.wallet.domain.application.service.WalletAccountMismatchException;
import com.zero.wallet.domain.application.service.WalletNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

/**
 * Consumes wallet refund requests (e.g. voided bets) and invokes the wallet application layer.
 */
@Component
public class WalletRefundRequestedConsumer extends KafkaEventConsumer<WalletRefundRequestedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(WalletRefundRequestedConsumer.class);
    private static final Set<String> EVENT_TYPES = Set.of(
            "account.wallet.refund.requested.v1",
            "account.wallet.refund-requested.v1"
    );

    private final WalletApplicationService walletApplicationService;
    private final WalletCommandDeadLetterPublisher deadLetterPublisher;
    private final ProtobufEnvelopeMapper envelopeMapper;

    public WalletRefundRequestedConsumer(WalletApplicationService walletApplicationService,
                                         ProtobufEnvelopeMapper envelopeMapper,
                                         EnvelopeValidator envelopeValidator,
                                         PayloadValidator payloadValidator,
                                         WalletCommandDeadLetterPublisher deadLetterPublisher) {
        super(envelopeValidator, payloadValidator);
        this.walletApplicationService = walletApplicationService;
        this.envelopeMapper = envelopeMapper;
        this.deadLetterPublisher = deadLetterPublisher;
    }

    @KafkaListener(topics = KafkaTopics.WALLET_COMMANDS, groupId = "wallet-refund-requests")
    public void onMessage(@Payload byte[] payload) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
            String eventType = proto.getMetadata().getEventType();
            if (!EVENT_TYPES.contains(eventType)) {
                LOGGER.debug("Ignoring wallet event type {}", eventType);
                return;
            }
            EventEnvelope<WalletRefundRequestedData> envelope =
                    envelopeMapper.fromProto(proto, WalletRefundRequestedData.class);
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize wallet refund request", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<WalletRefundRequestedData> envelope) {
        WalletRefundRequestedData payload = envelope.payload();
        RefundWalletCommand command = new RefundWalletCommand(
                payload.accountId(),
                payload.walletId(),
                payload.amount(),
                payload.referenceId(),
                payload.reason(),
                payload.currency(),
                resolveCorrelationId(envelope, payload)
        );
        try {
            walletApplicationService.refund(command);
        } catch (WalletAccountMismatchException | IllegalArgumentException ex) {
            LOGGER.info("Wallet refund failed validation for wallet {} and reference {}: {}", command.walletId(), command.referenceId(), ex.getMessage());
        } catch (WalletNotFoundException ex) {
            LOGGER.info("Wallet {} not found for refund reference {}", command.walletId(), command.referenceId());
        } catch (RuntimeException ex) {
            LOGGER.error("Wallet refund command failed unexpectedly for wallet {} ref {}", command.walletId(), command.referenceId(), ex);
            deadLetterPublisher.publish(envelope, "SYSTEM_ERROR", resolveIdempotencyKey(payload), ex);
        }
    }

    private String resolveCorrelationId(EventEnvelope<WalletRefundRequestedData> envelope,
                                        WalletRefundRequestedData payload) {
        return Optional.ofNullable(envelope.correlationId())
                .filter(id -> !id.isBlank())
                .orElseGet(() -> payload.correlationId() != null ? payload.correlationId() : payload.requestId());
    }

    private String resolveIdempotencyKey(WalletRefundRequestedData payload) {
        if (payload.requestId() != null && !payload.requestId().isBlank()) {
            return payload.requestId();
        }
        return payload.referenceId();
    }
}
