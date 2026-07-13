package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.dividend.CarryForwardDividendDeclaredData;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardPostDeclarationOrchestrator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
class CarryForwardDividendDeclaredConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(CarryForwardDividendDeclaredConsumer.class);
    private static final String EVENT_TYPE = "settlement.carry-forward.dividend-declared.v1";

    private final JsonEventEnvelopeReader jsonEnvelopeReader;
    private final CarryForwardPostDeclarationOrchestrator orchestrator;

    CarryForwardDividendDeclaredConsumer(JsonEventEnvelopeReader jsonEnvelopeReader,
                                         CarryForwardPostDeclarationOrchestrator orchestrator) {
        this.jsonEnvelopeReader = jsonEnvelopeReader;
        this.orchestrator = orchestrator;
    }

    @KafkaListener(topics = KafkaTopics.DIVIDEND_EVENTS, groupId = "settlement-carry-forward-declared")
    public void onMessage(@Payload String payload) {
        byte[] jsonBytes = payload.getBytes(StandardCharsets.UTF_8);
        try {
            String eventType = jsonEnvelopeReader.eventType(jsonBytes);
            if (!EVENT_TYPE.equals(eventType)) {
                LOGGER.debug("Ignoring dividend event for carry-forward target resolution eventType={}", eventType);
                return;
            }
            EventEnvelope<CarryForwardDividendDeclaredData> envelope =
                    jsonEnvelopeReader.fromJson(jsonBytes, CarryForwardDividendDeclaredData.class);
            orchestrator.process(envelope.payload());
        } catch (IOException ex) {
            throw new IllegalArgumentException("Failed to deserialize carry-forward dividend declared event", ex);
        }
    }
}
