package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.wagering.domain.application.service.BetPlacementSaga;
import com.zero.wagering.domain.application.service.BetPlacementSagaRepository;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class WalletRefundedConsumer extends KafkaEventConsumer<WalletRefundedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(WalletRefundedConsumer.class);
    private static final String EVENT_TYPE = "account.wallet.refunded.v1";

    private final BetPlacementSagaRepository sagaRepository;
    private final PlaceBetApplicationService placeBetApplicationService;
    private final JsonEventEnvelopeReader jsonEnvelopeReader;

    WalletRefundedConsumer(BetPlacementSagaRepository sagaRepository,
                           PlaceBetApplicationService placeBetApplicationService,
                           JsonEventEnvelopeReader jsonEnvelopeReader,
                           EnvelopeValidator envelopeValidator,
                           PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.sagaRepository = sagaRepository;
        this.placeBetApplicationService = placeBetApplicationService;
        this.jsonEnvelopeReader = jsonEnvelopeReader;
    }

    @KafkaListener(topics = KafkaTopics.WALLET_EVENTS, groupId = "wagering-wallet-refunded")
    public void onMessage(@Payload byte[] payload) {
        try {
            String eventType = jsonEnvelopeReader.eventType(payload);
            if (!EVENT_TYPE.equals(eventType)) {
                LOGGER.debug("Ignoring wallet event type {}", eventType);
                return;
            }
            EventEnvelope<WalletRefundedData> envelope = jsonEnvelopeReader.fromJson(payload, WalletRefundedData.class);
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize wallet refunded event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<WalletRefundedData> envelope) {
        WalletRefundedData payload = envelope.payload();
        Optional<BetPlacementSaga> saga = resolveSaga(envelope, payload);
        if (saga.isEmpty()) {
            LOGGER.warn("No saga found for wallet refund referenceId={} correlationId={}",
                    payload.referenceId(),
                    envelope.correlationId());
            return;
        }
        placeBetApplicationService.finalizeAfterWalletRefund(saga.get(), payload, envelope.timestamp());
    }

    private Optional<BetPlacementSaga> resolveSaga(EventEnvelope<WalletRefundedData> envelope,
                                                   WalletRefundedData payload) {
        String referenceId = payload.referenceId();
        if (referenceId == null || referenceId.isBlank()) {
            LOGGER.warn("Wallet refund missing referenceId; skipping");
            return Optional.empty();
        }

        String ticketIdFromReference = extractTicketId(referenceId);
        if (ticketIdFromReference != null) {
            Optional<BetPlacementSaga> byTicket = sagaRepository.findByTicketId(ticketIdFromReference);
            if (byTicket.isPresent()) {
                return byTicket;
            }
        }

        String correlationId = envelope.correlationId();
        if (correlationId != null && !correlationId.isBlank()) {
            Optional<BetPlacementSaga> byRequest = sagaRepository.findByRequestId(correlationId);
            if (byRequest.isPresent()) {
                return byRequest;
            }
        }

        return sagaRepository.findByTicketId(referenceId);
    }

    private String extractTicketId(String referenceId) {
        if (referenceId.startsWith("refund:")) {
            String suffix = referenceId.substring("refund:".length());
            int separator = suffix.indexOf(':');
            return separator >= 0 ? suffix.substring(0, separator) : suffix;
        }
        return null;
    }
}
