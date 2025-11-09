package com.zero.event.messaging.publisher;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolActivatedData;
import com.zero.common.domain.events.pool.PoolCancelledData;
import com.zero.common.domain.events.race.RaceCancelledData;
import com.zero.common.domain.events.race.RaceClosedData;
import com.zero.common.domain.events.race.RaceCreatedData;
import com.zero.common.domain.events.race.RaceOpenedData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class KafkaRaceEventPublisher implements RaceEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaRaceEventPublisher.class);
    private static final String SOURCE_SERVICE = "event-service";
    private static final String EVENT_VERSION = "v1";
    private static final String SCHEMA_BASE = "https://schemas.zero-project.io/";
    private static final String SCHEMA_POOL_ACTIVATED = SCHEMA_BASE + "pool.activated.v1.json";
    private static final String SCHEMA_POOL_CANCELLED = SCHEMA_BASE + "pool.cancelled.v1.json";
    private static final String SCHEMA_RACE_CREATED = SCHEMA_BASE + "race.created.v1.json";
    private static final String SCHEMA_RACE_OPENED = SCHEMA_BASE + "race.opened.v1.json";
    private static final String SCHEMA_RACE_CLOSED = SCHEMA_BASE + "race.closed.v1.json";
    private static final String SCHEMA_RACE_RESULT = SCHEMA_BASE + "race.result.v1.json";
    private static final String SCHEMA_RACE_CANCELLED = SCHEMA_BASE + "race.abandoned.v1.json";
    private static final String TOPIC_POOL_ACTIVATED = "pool.activated";
    private static final String TOPIC_POOL_CANCELLED = "pool.cancelled";
    private static final String TOPIC_RACE_CREATED = "race.created";
    private static final String TOPIC_RACE_OPENED = "race.opened";
    private static final String TOPIC_RACE_CLOSED = "race.closed";
    private static final String TOPIC_RACE_RESULT = "race.result";
    private static final String TOPIC_RACE_CANCELLED = "race.abandoned";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final KafkaEventPublisher kafkaEventPublisher;

    public KafkaRaceEventPublisher(KafkaTemplate<String, String> kafkaTemplate,
                                   ObjectMapper objectMapper,
                                   KafkaEventPublisher kafkaEventPublisher) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.kafkaEventPublisher = kafkaEventPublisher;
    }

    @Override
    public void publishAll(List<RaceDomainEvent> events) {
        for (RaceDomainEvent event : events) {
            if (publishPoolLifecycleEvent(event)) {
                continue;
            }
            if (publishRaceEvents(event)) {
                continue;
            }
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
        return null;
    }

    private boolean publishPoolLifecycleEvent(RaceDomainEvent event) {
        if (event instanceof PoolActivatedEvent activated) {
            PoolActivatedData payload = new PoolActivatedData(
                    activated.poolId().toString(),
                    activated.raceId().toString(),
                    activated.poolCode(),
                    activated.occurredAt()
            );
            publishEnvelope(
                    TOPIC_POOL_ACTIVATED,
                    "pool.activated.v1",
                    SCHEMA_POOL_ACTIVATED,
                    activated.poolId().toString(),
                    activated.eventId(),
                    activated.occurredAt(),
                    activated.metadata(),
                    payload
            );
            return true;
        }
        if (event instanceof PoolCancelledEvent cancelled) {
            PoolCancelledData payload = new PoolCancelledData(
                    cancelled.poolId().toString(),
                    cancelled.raceId().toString(),
                    cancelled.poolCode(),
                    cancelled.reason(),
                    cancelled.occurredAt()
            );
            publishEnvelope(
                    TOPIC_POOL_CANCELLED,
                    "pool.cancelled.v1",
                    SCHEMA_POOL_CANCELLED,
                    cancelled.poolId().toString(),
                    cancelled.eventId(),
                    cancelled.occurredAt(),
                    cancelled.metadata(),
                    payload
            );
            return true;
        }
        return false;
    }

    private boolean publishRaceEvents(RaceDomainEvent event) {
        if (event instanceof RaceCreatedEvent created) {
            RaceCreatedData payload = new RaceCreatedData(
                    created.raceId().toString(),
                    created.meetingId().toString(),
                    created.raceNumber(),
                    created.scheduledStartTime().toInstant(),
                    created.meetingName(),
                    created.venue(),
                    created.occurredAt()
            );
            publishEnvelope(
                    TOPIC_RACE_CREATED,
                    "race.created.v1",
                    SCHEMA_RACE_CREATED,
                    created.raceId().toString(),
                    created.eventId(),
                    created.occurredAt(),
                    created.metadata(),
                    payload
            );
            return true;
        }
        if (event instanceof RaceOpenedEvent opened) {
            RaceOpenedData payload = new RaceOpenedData(
                    opened.raceId().toString(),
                    opened.meetingId().toString(),
                    opened.raceNumber(),
                    List.of(),
                    opened.scheduledStartTime().toInstant(),
                    opened.occurredAt()
            );
            publishEnvelope(
                    TOPIC_RACE_OPENED,
                    "race.opened.v1",
                    SCHEMA_RACE_OPENED,
                    opened.raceId().toString(),
                    opened.eventId(),
                    opened.occurredAt(),
                    opened.metadata(),
                    payload
            );
            return true;
        }
        if (event instanceof RaceCancelledEvent cancelled) {
            RaceCancelledData payload = new RaceCancelledData(
                    cancelled.raceId().toString(),
                    cancelled.meetingId().toString(),
                    cancelled.raceNumber(),
                    cancelled.reason(),
                    cancelled.occurredAt()
            );
            publishEnvelope(
                    TOPIC_RACE_CANCELLED,
                    "race.abandoned.v1",
                    SCHEMA_RACE_CANCELLED,
                    cancelled.raceId().toString(),
                    cancelled.eventId(),
                    cancelled.occurredAt(),
                    cancelled.metadata(),
                    payload
            );
            return true;
        }
        if (event instanceof RaceClosedEvent closed) {
            RaceClosedData payload = new RaceClosedData(
                    closed.raceId().toString(),
                    List.of(),
                    closed.occurredAt(),
                    "RACE_CLOSED"
            );
            publishEnvelope(
                    TOPIC_RACE_CLOSED,
                    "race.closed.v1",
                    SCHEMA_RACE_CLOSED,
                    closed.raceId().toString(),
                    closed.eventId(),
                    closed.occurredAt(),
                    closed.metadata(),
                    payload
            );
            return true;
        }
        if (event instanceof RaceResultPublishedEvent resultPublished) {
            RaceResultPublishedData payload = new RaceResultPublishedData(
                    resultPublished.raceId().toString(),
                    parsePlacings(resultPublished.officialOutcome()),
                    List.of(),
                    resultPublished.occurredAt(),
                    resultPublished.sourceSystem()
            );
            publishEnvelope(
                    TOPIC_RACE_RESULT,
                    "race.result.v1",
                    SCHEMA_RACE_RESULT,
                    resultPublished.raceId().toString(),
                    resultPublished.eventId(),
                    resultPublished.occurredAt(),
                    resultPublished.metadata(),
                    payload
            );
            return true;
        }
        return false;
    }

    private <T> void publishEnvelope(String topic,
                                     String eventType,
                                     String schemaRef,
                                     String partitionKey,
                                     UUID eventId,
                                     Instant occurredAt,
                                     LifecycleMetadata metadata,
                                     T payload) {
        try {
            EventEnvelope.Builder<T> builder = EventEnvelope.<T>builder(
                            eventId.toString(),
                            eventType,
                            EVENT_VERSION,
                            occurredAt,
                            SOURCE_SERVICE,
                            payload)
                    .correlationId(resolveCorrelationId(metadata, partitionKey))
                    .partitionKey(partitionKey)
                    .schemaRef(schemaRef)
                    .schemaVersion("1")
                    .producedAt(occurredAt);

            if (metadata != null && metadata.causationId() != null) {
                builder.causationId(metadata.causationId());
            }

            kafkaEventPublisher.publish(topic, builder.build());
            log.debug("Published event {} to topic {}", eventId, topic);
        } catch (RuntimeException ex) {
            throw new RaceEventPublishingException(
                    "Failed to publish event %s to topic %s".formatted(eventType, topic),
                    ex
            );
        }
    }

    private String resolveCorrelationId(LifecycleMetadata metadata, String fallback) {
        if (metadata != null && metadata.correlationId() != null) {
            return metadata.correlationId();
        }
        return fallback;
    }

    private List<RaceRunnerResult> parsePlacings(String officialOutcome) {
        if (officialOutcome == null || officialOutcome.isBlank()) {
            return List.of();
        }
        String[] tokens = officialOutcome.split("[,\\s-]+");
        List<RaceRunnerResult> placings = new ArrayList<>(tokens.length);
        int position = 1;
        for (String token : tokens) {
            String runner = token.trim();
            if (runner.isEmpty()) {
                continue;
            }
            placings.add(new RaceRunnerResult(position++, runner, false));
        }
        return placings;
    }

    private LegacyEventEnvelope envelope(String eventType,
                                         UUID eventId,
                                         Instant occurredAt,
                                         LifecycleMetadata metadata,
                                         Map<String, Object> payload) {
        return new LegacyEventEnvelope(
                eventId,
                eventType,
                occurredAt,
                SOURCE_SERVICE,
                metadata.correlationId(),
                metadata.causationId(),
                payload
        );
    }

    private record OutboundMessage(String topic, String key, LegacyEventEnvelope envelope) {
    }

    private record LegacyEventEnvelope(UUID eventId,
                                       String eventType,
                                       Instant occurredAt,
                                       String sourceService,
                                       String correlationId,
                                       String causationId,
                                       Map<String, Object> payload) {
    }
}
