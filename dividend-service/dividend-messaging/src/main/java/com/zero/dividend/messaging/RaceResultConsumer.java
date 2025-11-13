package com.zero.dividend.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.dividend.domain.application.service.DividendCalculationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class RaceResultConsumer extends KafkaEventConsumer<RaceResultPublishedData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(RaceResultConsumer.class);
    private static final Set<String> SUPPORTED_EVENT_TYPES = Set.of("RaceResultPublished", "race.result.published.v1");
    private static final String SCHEMA_REFERENCE = "events/race.result-published.json";

    private final DividendCalculationService calculationService;
    private final ProtobufEnvelopeMapper envelopeMapper;

    public RaceResultConsumer(DividendCalculationService calculationService,
                              ProtobufEnvelopeMapper envelopeMapper,
                              EnvelopeValidator envelopeValidator,
                              PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.calculationService = calculationService;
        this.envelopeMapper = envelopeMapper;
    }

    @KafkaListener(topics = KafkaTopics.EVENT_EVENTS, groupId = "dividend-race-results")
    public void onMessage(@Payload byte[] payload) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
            EventEnvelope<RaceResultPublishedData> envelope = envelopeMapper.fromProto(proto, RaceResultPublishedData.class);
            if (!SUPPORTED_EVENT_TYPES.contains(envelope.eventType())) {
                LOGGER.debug("Ignoring race event {}", envelope.eventType());
                return;
            }
            consume(envelope, SCHEMA_REFERENCE);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize race result event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<RaceResultPublishedData> envelope) {
        calculationService.handleRaceResult(envelope.payload());
    }
}
