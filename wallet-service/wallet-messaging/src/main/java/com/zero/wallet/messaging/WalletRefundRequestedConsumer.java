package com.zero.wallet.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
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

/**
 * Consumes wallet refund requests (e.g. voided bets) and invokes the wallet application layer.
 */
@Component
public class WalletRefundRequestedConsumer extends KafkaEventConsumer<WalletRefundRequestedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(WalletRefundRequestedConsumer.class);
    private static final String EVENT_TYPE = "account.wallet.refund.requested.v1";
    private static final String SCHEMA_REFERENCE = "events/account.wallet.refund-requested.v1.json";

    private final WalletApplicationService walletApplicationService;
    private final WalletCommandDeadLetterPublisher deadLetterPublisher;

    public WalletRefundRequestedConsumer(WalletApplicationService walletApplicationService,
                                         EnvelopeValidator envelopeValidator,
                                         PayloadValidator payloadValidator,
                                         WalletCommandDeadLetterPublisher deadLetterPublisher) {
        super(envelopeValidator, payloadValidator);
        this.walletApplicationService = walletApplicationService;
        this.deadLetterPublisher = deadLetterPublisher;
    }

    @KafkaListener(topics = KafkaTopics.WALLET_COMMANDS, groupId = "wallet-refund-requests")
    public void onMessage(@Payload EventEnvelope<WalletRefundRequestedData> envelope) {
        if (!EVENT_TYPE.equals(envelope.eventType())) {
            LOGGER.debug("Ignoring wallet event type {}", envelope.eventType());
            return;
        }
        consume(envelope, SCHEMA_REFERENCE);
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
                envelope.correlationId()
        );
        try {
            walletApplicationService.refund(command);
        } catch (WalletAccountMismatchException | IllegalArgumentException ex) {
            LOGGER.info("Wallet refund failed validation for wallet {} and reference {}: {}", command.walletId(), command.referenceId(), ex.getMessage());
        } catch (WalletNotFoundException ex) {
            LOGGER.info("Wallet {} not found for refund reference {}", command.walletId(), command.referenceId());
        } catch (RuntimeException ex) {
            LOGGER.error("Wallet refund command failed unexpectedly for wallet {} ref {}", command.walletId(), command.referenceId(), ex);
            deadLetterPublisher.publish(envelope, "SYSTEM_ERROR", command.referenceId(), ex);
        }
    }
}
