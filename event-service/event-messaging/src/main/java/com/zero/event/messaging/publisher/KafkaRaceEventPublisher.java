package com.zero.event.messaging.publisher;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.event.application.port.out.RaceEventPublisher;
import com.zero.event.domain.event.PoolActivatedEvent;
import com.zero.event.domain.event.PoolCancelledEvent;
import com.zero.event.domain.event.RaceCancelledEvent;
import com.zero.event.domain.event.RaceClosedEvent;
import com.zero.event.domain.event.RaceCreatedEvent;
import com.zero.event.domain.event.RaceDomainEvent;
import com.zero.event.domain.event.RaceOpenedEvent;
import com.zero.event.domain.event.RaceResultPublishedEvent;
import com.zero.event.domain.model.LifecycleMetadata;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class KafkaRaceEventPublisher implements RaceEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaRaceEventPublisher.class);
    private static final String SOURCE_SERVICE = "event-service";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public KafkaRaceEventPublisher(KafkaTemplate<String, String> kafkaTemplate,
                                   ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publishAll(List<RaceDomainEvent> events) {
        for (RaceDomainEvent event : events) {
            OutboundMessage message = mapEvent(event);
            if (message == null) {
                log.debug("Skipping event {} because no topic mapping found", event.getClass().getSimpleName());
                continue;
            }
            try {
                String payload = objectMapper.writeValueAsString(message.envelope());
                ProducerRecord<String, String> record = new ProducerRecord<>(
                        message.topic(),
                        message.key(),
                        payload
                );
                kafkaTemplate.send(record);
                log.debug("Published event {} to topic {}", event.eventId(), message.topic());
            } catch (JsonProcessingException e) {
                throw new RaceEventPublishingException("Failed to serialize event %s".formatted(event), e);
            }
        }
    }

    private OutboundMessage mapEvent(RaceDomainEvent event) {
        if (event instanceof RaceCreatedEvent created) {
            return new OutboundMessage(
                    "race.created",
                    created.raceId().toString(),
                    envelope("race.created", created.eventId(), created.occurredAt(), created.metadata(),
                            Map.of(
                                    "raceId", created.raceId(),
                                    "meetingId", created.meetingId(),
                                    "raceNumber", created.raceNumber(),
                                    "scheduledStartTime", created.scheduledStartTime(),
                                    "meetingName", created.meetingName(),
                                    "venue", created.venue()
                            ))
            );
        }
        if (event instanceof RaceOpenedEvent opened) {
            return new OutboundMessage(
                    "race.opened",
                    opened.raceId().toString(),
                    envelope("race.opened", opened.eventId(), opened.occurredAt(), opened.metadata(),
                            Map.of(
                                    "raceId", opened.raceId(),
                                    "meetingId", opened.meetingId(),
                                    "raceNumber", opened.raceNumber(),
                                    "scheduledStartTime", opened.scheduledStartTime(),
                                    "venue", opened.venue()
                            ))
            );
        }
        if (event instanceof RaceClosedEvent closed) {
            return new OutboundMessage(
                    "race.closed",
                    closed.raceId().toString(),
                    envelope("race.closed", closed.eventId(), closed.occurredAt(), closed.metadata(),
                            Map.of(
                                    "raceId", closed.raceId(),
                                    "meetingId", closed.meetingId(),
                                    "raceNumber", closed.raceNumber()
                            ))
            );
        }
        if (event instanceof RaceResultPublishedEvent resultPublished) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("raceId", resultPublished.raceId());
            payload.put("meetingId", resultPublished.meetingId());
            payload.put("raceNumber", resultPublished.raceNumber());
            payload.put("officialOutcome", resultPublished.officialOutcome());
            payload.put("sourceSystem", resultPublished.sourceSystem());
            payload.put("remarks", resultPublished.remarks());
            return new OutboundMessage(
                    "race.result",
                    resultPublished.raceId().toString(),
                    envelope("race.result", resultPublished.eventId(), resultPublished.occurredAt(), resultPublished.metadata(), payload)
            );
        }
        if (event instanceof RaceCancelledEvent cancelled) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("raceId", cancelled.raceId());
            payload.put("meetingId", cancelled.meetingId());
            payload.put("raceNumber", cancelled.raceNumber());
            payload.put("reason", cancelled.reason());
            return new OutboundMessage(
                    "race.abandoned",
                    cancelled.raceId().toString(),
                    envelope("race.abandoned", cancelled.eventId(), cancelled.occurredAt(), cancelled.metadata(), payload)
            );
        }
        if (event instanceof PoolActivatedEvent poolActivated) {
            return new OutboundMessage(
                    "pool.activated",
                    poolActivated.poolId().toString(),
                    envelope("pool.activated", poolActivated.eventId(), poolActivated.occurredAt(), poolActivated.metadata(),
                            Map.of(
                                    "raceId", poolActivated.raceId(),
                                    "poolId", poolActivated.poolId(),
                                    "poolCode", poolActivated.poolCode()
                            ))
            );
        }
        if (event instanceof PoolCancelledEvent poolCancelled) {
            return new OutboundMessage(
                    "pool.cancelled",
                    poolCancelled.poolId().toString(),
                    envelope("pool.cancelled", poolCancelled.eventId(), poolCancelled.occurredAt(), poolCancelled.metadata(),
                            Map.of(
                                    "raceId", poolCancelled.raceId(),
                                    "poolId", poolCancelled.poolId(),
                                    "poolCode", poolCancelled.poolCode(),
                                    "reason", poolCancelled.reason()
                            ))
            );
        }
        return null;
    }

    private EventEnvelope envelope(String eventType,
                                   UUID eventId,
                                   Instant occurredAt,
                                   LifecycleMetadata metadata,
                                   Map<String, Object> payload) {
        return new EventEnvelope(
                eventId,
                eventType,
                occurredAt,
                SOURCE_SERVICE,
                metadata.correlationId(),
                metadata.causationId(),
                payload
        );
    }

    private record OutboundMessage(String topic, String key, EventEnvelope envelope) {
    }

    private record EventEnvelope(UUID eventId,
                                 String eventType,
                                 Instant occurredAt,
                                 String sourceService,
                                 String correlationId,
                                 String causationId,
                                 Map<String, Object> payload) {
    }
}
