package com.zero.wallet.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.settlement.BetAdjustmentComputedData;
import com.zero.wallet.domain.application.service.HandleBetAdjustmentCommand;
import com.zero.wallet.domain.application.service.WalletRectificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class BetAdjustmentComputedConsumer extends KafkaEventConsumer<BetAdjustmentComputedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(BetAdjustmentComputedConsumer.class);
    private static final String CANONICAL_EVENT_TYPE = "bet.adjustment.computed.v1";
    private static final String LEGACY_EVENT_TYPE = "bet-adjustment.computed.v1";

    private final WalletRectificationService rectificationService;
    private final ProtobufEnvelopeMapper envelopeMapper;

    public BetAdjustmentComputedConsumer(WalletRectificationService rectificationService,
                                         ProtobufEnvelopeMapper envelopeMapper,
                                         EnvelopeValidator envelopeValidator,
                                         PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.rectificationService = rectificationService;
        this.envelopeMapper = envelopeMapper;
    }

    @KafkaListener(topics = KafkaTopics.SETTLEMENT_EVENTS, groupId = "wallet-bet-adjustments")
    public void onMessage(@Payload byte[] payload) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
            String eventType = proto.getMetadata().getEventType();
            if (!CANONICAL_EVENT_TYPE.equals(eventType) && !LEGACY_EVENT_TYPE.equals(eventType)) {
                LOGGER.debug("Ignoring settlement event type {}", eventType);
                return;
            }
            EventEnvelope<BetAdjustmentComputedData> envelope =
                    envelopeMapper.fromProto(proto, BetAdjustmentComputedData.class);
            consume(normalizeEventType(envelope));
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize bet adjustment computed event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<BetAdjustmentComputedData> envelope) {
        BetAdjustmentComputedData payload = envelope.payload();
        rectificationService.handle(new HandleBetAdjustmentCommand(
                envelope.eventId(),
                resolveCorrelationId(envelope, payload),
                payload.accountId(),
                payload.betId(),
                payload.raceId(),
                payload.poolId(),
                payload.fromDividendVersion(),
                payload.toDividendVersion(),
                payload.delta(),
                payload.currency(),
                payload.payoutChannel(),
                payload.bettorFinality(),
                payload.occurredAt()
        ));
    }

    private String resolveCorrelationId(EventEnvelope<BetAdjustmentComputedData> envelope,
                                        BetAdjustmentComputedData payload) {
        return Optional.ofNullable(envelope.correlationId())
                .filter(id -> !id.isBlank())
                .orElseGet(payload::betId);
    }

    private EventEnvelope<BetAdjustmentComputedData> normalizeEventType(EventEnvelope<BetAdjustmentComputedData> envelope) {
        if (CANONICAL_EVENT_TYPE.equals(envelope.eventType())) {
            return envelope;
        }
        return EventEnvelope.builder(
                        envelope.eventId(),
                        CANONICAL_EVENT_TYPE,
                        envelope.eventVersion(),
                        envelope.occurredAt(),
                        envelope.source(),
                        envelope.payload())
                .correlationId(envelope.correlationId())
                .causationId(envelope.causationId().orElse(null))
                .tenantId(envelope.tenantId().orElse(null))
                .producedAt(envelope.producedAt())
                .partitionKey(envelope.partitionKey().orElse(null))
                .schemaRef(envelope.schemaRef().orElse(null))
                .schemaVersion(envelope.schemaVersion().orElse(null))
                .metadata(envelope.metadata())
                .build();
    }
}
