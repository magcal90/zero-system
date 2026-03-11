package com.zero.wallet.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.wallet.domain.application.service.DebitWalletCommand;
import com.zero.wallet.domain.application.service.WalletAccountMismatchException;
import com.zero.wallet.domain.application.service.WalletApplicationService;
import com.zero.wallet.domain.application.service.WalletNotFoundException;
import com.zero.wallet.domain.core.WalletInsufficientFundsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Consumes wallet debit requests and delegates to the wallet application service, applying DLQ semantics
 * for unexpected failures as described in ADR-010.
 */
@Component
class WalletDebitRequestedConsumer extends KafkaEventConsumer<WalletDebitRequestedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(WalletDebitRequestedConsumer.class);
    private static final String EVENT_TYPE = "account.wallet.debit-requested.v1";

    private final WalletApplicationService walletApplicationService;
    private final WalletCommandDeadLetterPublisher deadLetterPublisher;
    private final ProtobufEnvelopeMapper envelopeMapper;

    WalletDebitRequestedConsumer(WalletApplicationService walletApplicationService,
                                 ProtobufEnvelopeMapper envelopeMapper,
                                 EnvelopeValidator envelopeValidator,
                                 PayloadValidator payloadValidator,
                                 WalletCommandDeadLetterPublisher deadLetterPublisher) {
        super(envelopeValidator, payloadValidator);
        this.walletApplicationService = walletApplicationService;
        this.envelopeMapper = envelopeMapper;
        this.deadLetterPublisher = deadLetterPublisher;
    }

    @KafkaListener(topics = KafkaTopics.WALLET_COMMANDS, groupId = "wallet-debit-requests")
    public void onMessage(@Payload byte[] payload) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
            String eventType = proto.getMetadata().getEventType();
            if (!EVENT_TYPE.equals(eventType)) {
                LOGGER.debug("Ignoring wallet event type {}", eventType);
                return;
            }
            EventEnvelope<WalletDebitRequestedData> envelope =
                    envelopeMapper.fromProto(proto, WalletDebitRequestedData.class);
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize wallet debit request", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<WalletDebitRequestedData> envelope) {
        WalletDebitRequestedData payload = envelope.payload();
        DebitWalletCommand command = new DebitWalletCommand(
                payload.accountId(),
                payload.walletId(),
                payload.amount(),
                payload.referenceId(),
                payload.reason(),
                payload.currency(),
                resolveCorrelationId(envelope, payload)
        );
        try {
            walletApplicationService.debit(command);
        } catch (WalletAccountMismatchException | WalletNotFoundException | WalletInsufficientFundsException | IllegalArgumentException ex) {
            LOGGER.info("Wallet debit failed validation for wallet {} ref {}: {}", command.walletId(), command.referenceId(), ex.getMessage());
        } catch (RuntimeException ex) {
            LOGGER.error("Wallet debit command failed unexpectedly for wallet {} ref {}", command.walletId(), command.referenceId(), ex);
            deadLetterPublisher.publish(envelope, "SYSTEM_ERROR", resolveIdempotencyKey(payload), ex);
        }
    }

    private String resolveCorrelationId(EventEnvelope<WalletDebitRequestedData> envelope,
                                        WalletDebitRequestedData payload) {
        return Optional.ofNullable(envelope.correlationId())
                .filter(id -> !id.isBlank())
                .orElseGet(() -> payload.correlationId() != null ? payload.correlationId() : payload.requestId());
    }

    private String resolveIdempotencyKey(WalletDebitRequestedData payload) {
        if (payload.requestId() != null && !payload.requestId().isBlank()) {
            return payload.requestId();
        }
        return payload.referenceId();
    }
}
