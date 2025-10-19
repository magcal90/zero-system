package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.wagering.domain.application.service.BetPlacementSagaRepository;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.domain.application.service.BetPlacementSaga;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class WalletDebitAcknowledgedConsumer extends KafkaEventConsumer<WalletDebitedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(WalletDebitAcknowledgedConsumer.class);
    private static final String EVENT_TYPE = "account.wallet.debited.v1";
    private static final String SCHEMA_REFERENCE = "events/account.wallet.debited.v1.json";

    private final BetPlacementSagaRepository sagaRepository;
    private final PlaceBetApplicationService placeBetApplicationService;

    WalletDebitAcknowledgedConsumer(BetPlacementSagaRepository sagaRepository,
                                    PlaceBetApplicationService placeBetApplicationService,
                                    EnvelopeValidator envelopeValidator,
                                    PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.sagaRepository = sagaRepository;
        this.placeBetApplicationService = placeBetApplicationService;
    }

    @KafkaListener(topics = KafkaTopics.WALLET_EVENTS, groupId = "wagering-wallet-debit-acks")
    public void onMessage(@Payload EventEnvelope<WalletDebitedData> envelope) {
        if (!EVENT_TYPE.equals(envelope.eventType())) {
            LOGGER.debug("Ignoring wallet event type {}", envelope.eventType());
            return;
        }
        consume(envelope, SCHEMA_REFERENCE);
    }

    @Override
    protected void handle(EventEnvelope<WalletDebitedData> envelope) {
        WalletDebitedData payload = envelope.payload();
        String ticketId = payload.referenceId();
        if (ticketId == null || ticketId.isBlank()) {
            LOGGER.warn("Wallet debited event missing referenceId; skipping");
            return;
        }
        Optional<BetPlacementSaga> saga = sagaRepository.findByTicketId(ticketId);
        if (saga.isEmpty()) {
            LOGGER.warn("No saga found for wallet debit acknowledgment ticketId={}", ticketId);
            return;
        }
        placeBetApplicationService.completeBetAfterWalletDebit(saga.get(), payload, envelope.timestamp());
    }
}
