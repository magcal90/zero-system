package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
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

    private final BetPlacementSagaRepository sagaRepository;
    private final PlaceBetApplicationService placeBetApplicationService;
    private final ProtobufEnvelopeMapper envelopeMapper;

    WalletDebitAcknowledgedConsumer(BetPlacementSagaRepository sagaRepository,
                                    PlaceBetApplicationService placeBetApplicationService,
                                    ProtobufEnvelopeMapper envelopeMapper,
                                    EnvelopeValidator envelopeValidator,
                                    PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.sagaRepository = sagaRepository;
        this.placeBetApplicationService = placeBetApplicationService;
        this.envelopeMapper = envelopeMapper;
    }

    @KafkaListener(topics = KafkaTopics.WALLET_EVENTS, groupId = "wagering-wallet-debit-acks")
    public void onMessage(@Payload byte[] payload) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
            String eventType = proto.getMetadata().getEventType();
            if (!EVENT_TYPE.equals(eventType)) {
                LOGGER.debug("Ignoring wallet event type {}", eventType);
                return;
            }
            EventEnvelope<WalletDebitedData> envelope = envelopeMapper.fromProto(proto, WalletDebitedData.class);
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize wallet debited event", ex);
        }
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
