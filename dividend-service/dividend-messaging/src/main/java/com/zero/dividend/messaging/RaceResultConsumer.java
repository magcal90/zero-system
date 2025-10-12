package com.zero.dividend.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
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

    private final DividendCalculationService calculationService;

    public RaceResultConsumer(DividendCalculationService calculationService,
                              EnvelopeValidator envelopeValidator,
                              PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.calculationService = calculationService;
    }

    @KafkaListener(topics = KafkaTopics.RACE_EVENTS, groupId = "dividend-race-results")
    public void onMessage(@Payload EventEnvelope<RaceResultPublishedData> envelope) {
        if (!SUPPORTED_EVENT_TYPES.contains(envelope.eventType())) {
            LOGGER.debug("Ignoring race event {}", envelope.eventType());
            return;
        }
        consume(envelope, "");
    }

    @Override
    protected void handle(EventEnvelope<RaceResultPublishedData> envelope) {
        calculationService.handleRaceResult(envelope.payload());
    }
}
