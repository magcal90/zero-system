package com.zero.wagering.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.messaging.command.PlaceBetCommandMessage;
import com.zero.wagering.messaging.command.PlaceBetCommandMessageMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Consumes asynchronous place-bet commands delivered over Kafka.
 */
@Component
class PlaceBetCommandConsumer {

    private static final Logger log = LoggerFactory.getLogger(PlaceBetCommandConsumer.class);
    private static final String EVENT_TYPE_PLACE_BET = "wagering.place-bet.request.v1";
    private static final TypeReference<EventEnvelope<PlaceBetCommandMessage>> TYPE = new TypeReference<>() { };

    private final ObjectMapper objectMapper;
    private final JsonEventEnvelopeReader jsonEnvelopeReader;
    private final PlaceBetApplicationService placeBetApplicationService;

    PlaceBetCommandConsumer(ObjectMapper objectMapper,
                            JsonEventEnvelopeReader jsonEnvelopeReader,
                            PlaceBetApplicationService placeBetApplicationService) {
        this.objectMapper = objectMapper;
        this.jsonEnvelopeReader = jsonEnvelopeReader;
        this.placeBetApplicationService = placeBetApplicationService;
    }

    @KafkaListener(topics = KafkaTopics.WAGERING_COMMANDS, groupId = "wagering-place-bet")
    public void onMessage(@Payload byte[] message, ConsumerRecord<String, byte[]> record) {
        try {
            EventEnvelope<PlaceBetCommandMessage> envelope = jsonEnvelopeReader.fromJson(message, TYPE);
            if (!EVENT_TYPE_PLACE_BET.equals(envelope.eventType())) {
                log.debug("Ignoring event type {} on topic {}", envelope.eventType(), record.topic());
                return;
            }
            com.zero.wagering.domain.application.service.PlaceBetCommand command =
                    PlaceBetCommandMessageMapper.toDomain(envelope.payload());
            placeBetApplicationService.placeBet(command);
        } catch (RuntimeException ex) {
            log.error("Failed to process place-bet command on topic {} partition {} offset {}",
                    record.topic(), record.partition(), record.offset(), ex);
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to process place-bet command on topic {} partition {} offset {}",
                    record.topic(), record.partition(), record.offset(), ex);
            throw new IllegalStateException("Unable to process place bet command", ex);
        }
    }

    static byte[] buildJsonEnvelope(String eventId, PlaceBetCommandMessage payload, ObjectMapper mapper) {
        EventEnvelope<PlaceBetCommandMessage> envelope = new EventEnvelope<>(
                eventId,
                EVENT_TYPE_PLACE_BET,
                "v1",
                Instant.now(),
                "corr-" + eventId,
                "wagering-command",
                payload
        );
        try {
            return mapper.writeValueAsBytes(envelope);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize place-bet command envelope", ex);
        }
    }
}
