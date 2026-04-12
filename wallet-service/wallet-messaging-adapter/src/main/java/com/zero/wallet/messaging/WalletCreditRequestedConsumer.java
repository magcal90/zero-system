package com.zero.wallet.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.ContractViolationException;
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
    private static final String ERROR_VALIDATION = "VALIDATION_ERROR";
    private static final String ERROR_PROCESSING = "PROCESSING_ERROR";
    private static final String ERROR_SYSTEM = "SYSTEM_ERROR";
    private static final String ERROR_WALLET_NOT_FOUND = "WALLET_NOT_FOUND";
    private static final String ERROR_ACCOUNT_MISMATCH = "ACCOUNT_MISMATCH";
    private static final String ERROR_OUT_OF_ORDER_REFERENCE = "OUT_OF_ORDER_REFERENCE_CONFLICT";
    private static final String ERROR_MISMATCH_REFERENCE_AMOUNT = "MISMATCH_REFERENCE_AMOUNT";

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
        EventEnvelope<WalletCreditRequestedData> envelope;
        try {
            envelope = jsonEnvelopeReader.fromJson(payload, WalletCreditRequestedData.class);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize wallet credit request", ex);
            return;
        }
        if (!EVENT_TYPES.contains(envelope.eventType())) {
            LOGGER.debug("Ignoring wallet event type {}", envelope.eventType());
            return;
        }
        try {
            consume(envelope);
        } catch (IllegalArgumentException ex) {
            reject(envelope, ERROR_VALIDATION, ex);
            LOGGER.info("Wallet credit request rejected during validation for request {}: {}",
                    envelope.payload().requestId(), ex.getMessage());
        } catch (ContractViolationException ex) {
            reject(envelope, ERROR_VALIDATION, ex);
            LOGGER.error("Wallet credit request failed before command dispatch for request {}",
                    envelope.payload().requestId(), ex);
        } catch (RuntimeException ex) {
            reject(envelope, ERROR_PROCESSING, ex);
            LOGGER.error("Wallet credit request failed before command dispatch for request {}",
                    envelope.payload().requestId(), ex);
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
        } catch (WalletAccountMismatchException ex) {
            reject(envelope, ERROR_ACCOUNT_MISMATCH, ex);
            LOGGER.info("Wallet credit rejected (reason={}) for wallet {} reference {}: {}",
                    ERROR_ACCOUNT_MISMATCH, command.walletId(), command.referenceId(), ex.getMessage());
        } catch (IllegalArgumentException ex) {
            String reason = classifyIllegalArgument(ex);
            reject(envelope, reason, ex);
            LOGGER.info("Wallet credit rejected (reason={}) for wallet {} reference {}: {}",
                    reason, command.walletId(), command.referenceId(), ex.getMessage());
        } catch (WalletNotFoundException ex) {
            reject(envelope, ERROR_WALLET_NOT_FOUND, ex);
            LOGGER.info("Wallet credit rejected (reason={}) for wallet {} reference {}",
                    ERROR_WALLET_NOT_FOUND, command.walletId(), command.referenceId());
        } catch (RuntimeException ex) {
            LOGGER.error("Wallet credit command failed unexpectedly for wallet {} ref {}", command.walletId(), command.referenceId(), ex);
            reject(envelope, ERROR_SYSTEM, ex);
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

    private void reject(EventEnvelope<WalletCreditRequestedData> envelope, String reason, Throwable cause) {
        deadLetterPublisher.publish(envelope, reason, resolveIdempotencyKey(envelope.payload()), cause);
    }

    private String classifyIllegalArgument(IllegalArgumentException ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            return ERROR_VALIDATION;
        }
        if (message.contains("already exists as")) {
            return ERROR_OUT_OF_ORDER_REFERENCE;
        }
        if (message.contains("amount mismatch")) {
            return ERROR_MISMATCH_REFERENCE_AMOUNT;
        }
        return ERROR_VALIDATION;
    }
}
