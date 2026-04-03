package com.zero.event.messaging.publisher;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolActivatedData;
import com.zero.common.domain.events.pool.PoolCancelledData;
import com.zero.common.domain.events.race.RaceCancelledData;
import com.zero.common.domain.events.race.RaceClosedData;
import com.zero.common.domain.events.race.RaceCreatedData;
import com.zero.common.domain.events.race.RaceOpenedData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.event.application.port.output.RaceEventPublisher;
import com.zero.event.domain.event.PoolActivatedEvent;
import com.zero.event.domain.event.PoolCancelledEvent;
import com.zero.event.domain.event.RaceCancelledEvent;
import com.zero.event.domain.event.RaceClosedEvent;
import com.zero.event.domain.event.RaceCreatedEvent;
import com.zero.event.domain.event.RaceDomainEvent;
import com.zero.event.domain.event.RaceOpenedEvent;
import com.zero.event.domain.event.RaceResultPublishedEvent;
import com.zero.event.domain.model.LifecycleMetadata;
import com.zero.infrastructure.outbox.OutboxEventWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class KafkaRaceEventPublisher implements RaceEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaRaceEventPublisher.class);
    private static final String SOURCE_SERVICE = "event-service";
    private static final String EVENT_VERSION = "v1";
    private static final String EVENT_TOPIC = KafkaTopics.EVENT_EVENTS;

    private final OutboxEventWriter outboxEventWriter;

    public KafkaRaceEventPublisher(OutboxEventWriter outboxEventWriter) {
        this.outboxEventWriter = outboxEventWriter;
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
            log.debug("Skipping event {} because no topic mapping found", event.getClass().getSimpleName());
        }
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
                    EVENT_TOPIC,
                    "pool.activated.v1",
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
                    EVENT_TOPIC,
                    "pool.cancelled.v1",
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
                    EVENT_TOPIC,
                    "race.created.v1",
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
                    EVENT_TOPIC,
                    "race.opened.v1",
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
                    EVENT_TOPIC,
                    "race.abandoned.v1",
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
                    closed.poolIds().stream().map(UUID::toString).toList(),
                    closed.occurredAt(),
                    "RACE_CLOSED"
            );
            publishEnvelope(
                    EVENT_TOPIC,
                    "race.closed.v1",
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
                    EVENT_TOPIC,
                    "race.result.v1",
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
                    .producedAt(occurredAt);

            if (metadata != null && metadata.causationId() != null) {
                builder.causationId(metadata.causationId());
            }

            EventEnvelope<T> envelope = builder.build();
            outboxEventWriter.persist(resolveAggregateType(eventType), partitionKey, topic, envelope);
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

    private String resolveAggregateType(String eventType) {
        if (eventType.startsWith("pool.")) {
            return "pool";
        }
        return "race";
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
}
