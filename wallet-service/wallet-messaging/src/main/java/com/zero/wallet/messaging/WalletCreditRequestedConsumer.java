package com.zero.wallet.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.messaging.KafkaEventConsumer;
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

import java.util.Optional;
import java.util.Set;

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
    private final JsonEventEnvelopeReader jsonEnvelopeReader;

    public WalletCreditRequestedConsumer(WalletApplicationService walletApplicationService,
                                         JsonEventEnvelopeReader jsonEnvelopeReader,
                                         EnvelopeValidator envelopeValidator,
                                         PayloadValidator payloadValidator,
                                         WalletCommandDeadLetterPublisher deadLetterPublisher) {
        super(envelopeValidator, payloadValidator);
        this.walletApplicationService = walletApplicationService;
        this.jsonEnvelopeReader = jsonEnvelopeReader;
        this.deadLetterPublisher = deadLetterPublisher;
    }

    @KafkaListener(topics = KafkaTopics.WALLET_COMMANDS, groupId = "wallet-credit-requests")
    public void onMessage(@Payload byte[] payload) {
        try {
            EventEnvelope<WalletCreditRequestedData> envelope = jsonEnvelopeReader.fromJson(payload, WalletCreditRequestedData.class);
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
}
