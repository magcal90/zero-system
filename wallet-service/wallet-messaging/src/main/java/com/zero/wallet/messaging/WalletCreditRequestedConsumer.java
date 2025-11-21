package com.zero.wallet.messaging;

import com.zero.common.application.kafka.KafkaTopics;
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

/**
 * Consumes wallet credit requests emitted by settlement and triggers wallet payout commands.
 */
@Component
public class WalletCreditRequestedConsumer extends KafkaEventConsumer<WalletCreditRequestedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(WalletCreditRequestedConsumer.class);
    private static final String EVENT_TYPE = "account.wallet.credit.requested.v1";
    private static final String SCHEMA_REFERENCE = "events/account.wallet.credit-requested.v1.json";

    private final WalletApplicationService walletApplicationService;
    private final WalletCommandDeadLetterPublisher deadLetterPublisher;

    public WalletCreditRequestedConsumer(WalletApplicationService walletApplicationService,
                                         EnvelopeValidator envelopeValidator,
                                         PayloadValidator payloadValidator,
                                         WalletCommandDeadLetterPublisher deadLetterPublisher) {
        super(envelopeValidator, payloadValidator);
        this.walletApplicationService = walletApplicationService;
        this.deadLetterPublisher = deadLetterPublisher;
    }

    @KafkaListener(topics = KafkaTopics.WALLET_COMMANDS, groupId = "wallet-credit-requests")
    public void onMessage(@Payload EventEnvelope<WalletCreditRequestedData> envelope) {
        if (!EVENT_TYPE.equals(envelope.eventType())) {
            LOGGER.debug("Ignoring wallet event type {}", envelope.eventType());
            return;
        }
        consume(envelope, SCHEMA_REFERENCE);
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
                envelope.correlationId()
        );
        try {
            walletApplicationService.credit(command);
        } catch (WalletAccountMismatchException | IllegalArgumentException ex) {
            LOGGER.info("Wallet credit failed validation for wallet {} and reference {}: {}", command.walletId(), command.referenceId(), ex.getMessage());
        } catch (WalletNotFoundException ex) {
            LOGGER.info("Wallet {} not found for credit reference {}", command.walletId(), command.referenceId());
        } catch (RuntimeException ex) {
            LOGGER.error("Wallet credit command failed unexpectedly for wallet {} ref {}", command.walletId(), command.referenceId(), ex);
            deadLetterPublisher.publish(envelope, "SYSTEM_ERROR", command.referenceId(), ex);
        }
    }
}
