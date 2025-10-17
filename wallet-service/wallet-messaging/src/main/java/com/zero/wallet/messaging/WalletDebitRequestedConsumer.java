package com.zero.wallet.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.wallet.domain.application.service.DebitWalletCommand;
import com.zero.wallet.domain.application.service.WalletApplicationService;
import com.zero.wallet.domain.application.service.WalletAccountMismatchException;
import com.zero.wallet.domain.core.WalletInsufficientFundsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Consumes wallet debit requests emitted by upstream services and delegates them to the wallet application layer.
 */
@Component
public class WalletDebitRequestedConsumer extends KafkaEventConsumer<WalletDebitRequestedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(WalletDebitRequestedConsumer.class);
    private static final String EVENT_TYPE = "account.wallet.debit-requested.v1";
    private static final String SCHEMA_REFERENCE = "events/account.wallet.debit-requested.v1.json";

    private final WalletApplicationService walletApplicationService;

    public WalletDebitRequestedConsumer(WalletApplicationService walletApplicationService,
                                        EnvelopeValidator envelopeValidator,
                                        PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.walletApplicationService = walletApplicationService;
    }

    @KafkaListener(topics = KafkaTopics.WALLET_EVENTS, groupId = "wallet-debit-requests")
    public void onMessage(@Payload EventEnvelope<WalletDebitRequestedData> envelope) {
        if (!EVENT_TYPE.equals(envelope.eventType())) {
            LOGGER.debug("Ignoring wallet event type {}", envelope.eventType());
            return;
        }
        consume(envelope, SCHEMA_REFERENCE);
    }

    @Override
    protected void handle(EventEnvelope<WalletDebitRequestedData> envelope) {
        WalletDebitRequestedData payload = envelope.payload();
        DebitWalletCommand command = new DebitWalletCommand(
                payload.accountId(),
                payload.walletId(),
                payload.amount(),
                payload.referenceId(),
                "AUTOMATED_DEBIT",
                payload.currency(),
                envelope.correlationId()
        );
        try {
            walletApplicationService.debit(command);
        } catch (WalletInsufficientFundsException ex) {
            LOGGER.info("Wallet debit failed due to insufficient funds for wallet {} and reference {}", command.walletId(), command.referenceId());
        } catch (WalletAccountMismatchException | IllegalArgumentException ex) {
            LOGGER.info("Wallet debit failed validation for wallet {} and reference {}: {}", command.walletId(), command.referenceId(), ex.getMessage());
        }
    }
}
