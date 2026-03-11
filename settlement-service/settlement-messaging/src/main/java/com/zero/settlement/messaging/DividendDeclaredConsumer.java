package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.settlement.domain.application.service.SettlementProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class DividendDeclaredConsumer extends KafkaEventConsumer<DividendDeclaredData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(DividendDeclaredConsumer.class);
    private static final String EVENT_TYPE = "betting.dividend.declared.v1";

    private final SettlementProcessingService processingService;
    private final ProtobufEnvelopeMapper envelopeMapper;

    public DividendDeclaredConsumer(SettlementProcessingService processingService,
                                    ProtobufEnvelopeMapper envelopeMapper,
                                    EnvelopeValidator envelopeValidator,
                                    PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.processingService = processingService;
        this.envelopeMapper = envelopeMapper;
    }

    @KafkaListener(topics = KafkaTopics.DIVIDEND_EVENTS, groupId = "settlement-dividend-declared")
    public void onMessage(@Payload byte[] payload) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
            String eventType = proto.getMetadata().getEventType();
            if (!EVENT_TYPE.equals(eventType)) {
                LOGGER.debug("Ignoring dividend event {}", eventType);
                return;
            }
            EventEnvelope<DividendDeclaredData> envelope = envelopeMapper.fromProto(proto, DividendDeclaredData.class);
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize dividend declared event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<DividendDeclaredData> envelope) {
        processingService.settle(envelope);
    }
}
