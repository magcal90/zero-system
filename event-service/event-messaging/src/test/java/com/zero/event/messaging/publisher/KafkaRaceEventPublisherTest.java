package com.zero.event.messaging.publisher;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceCancelledData;
import com.zero.common.domain.events.race.RaceClosedData;
import com.zero.common.domain.events.race.RaceCreatedData;
import com.zero.common.domain.events.race.RaceOpenedData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.event.domain.event.RaceCancelledEvent;
import com.zero.event.domain.event.RaceClosedEvent;
import com.zero.event.domain.event.RaceCreatedEvent;
import com.zero.event.domain.event.RaceOpenedEvent;
import com.zero.event.domain.event.RaceResultPublishedEvent;
import com.zero.event.domain.model.LifecycleMetadata;
import com.zero.infrastructure.outbox.OutboxEventWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaRaceEventPublisherTest {

    private RecordingOutboxWriter outboxWriter;
    private KafkaRaceEventPublisher publisher;

    @BeforeEach
    void setUp() {
        outboxWriter = new RecordingOutboxWriter();
        publisher = new KafkaRaceEventPublisher(outboxWriter);
    }

    @Test
    void publishesRaceOpenedUsingTypedEnvelope() {
        RaceOpenedEvent event = new RaceOpenedEvent(
                UUID.randomUUID(),
                UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"),
                UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"),
                5,
                OffsetDateTime.of(2025, 1, 15, 10, 0, 0, 0, ZoneOffset.UTC),
                "Kranji",
                Instant.parse("2025-01-15T09:55:00Z"),
                new LifecycleMetadata("corr-1", "cause-1")
        );

        publisher.publishAll(List.of(event));

        assertPersisted("race", "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa", KafkaTopics.EVENT_EVENTS);
        assertThat(outboxWriter.envelope).isNotNull();
        assertThat(outboxWriter.envelope.eventType()).isEqualTo("race.opened.v1");
        assertThat(outboxWriter.envelope.partitionKey()).hasValue("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        assertThat(outboxWriter.envelope.payload()).isInstanceOf(RaceOpenedData.class);
    }

    @Test
    void publishesRaceCreatedUsingTypedEnvelope() {
        RaceCreatedEvent event = new RaceCreatedEvent(
                UUID.randomUUID(),
                UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee"),
                UUID.randomUUID(),
                2,
                OffsetDateTime.of(2025, 1, 12, 8, 30, 0, 0, ZoneOffset.UTC),
                "Singapore Turf Club",
                "Kranji",
                Instant.parse("2025-01-10T01:00:00Z"),
                LifecycleMetadata.empty()
        );

        publisher.publishAll(List.of(event));

        assertPersisted("race", "eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee", KafkaTopics.EVENT_EVENTS);
        assertThat(outboxWriter.envelope.eventType()).isEqualTo("race.created.v1");
        assertThat(outboxWriter.envelope.payload()).isInstanceOf(RaceCreatedData.class);
    }

    @Test
    void publishesRaceClosedUsingTypedEnvelope() {
        RaceClosedEvent event = new RaceClosedEvent(
                UUID.randomUUID(),
                UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"),
                UUID.randomUUID(),
                7,
                List.of(UUID.fromString("11111111-1111-1111-1111-111111111111")),
                Instant.parse("2025-02-01T03:00:00Z"),
                new LifecycleMetadata(null, null)
        );

        publisher.publishAll(List.of(event));

        assertPersisted("race", "cccccccc-cccc-cccc-cccc-cccccccccccc", KafkaTopics.EVENT_EVENTS);
        assertThat(outboxWriter.envelope.eventType()).isEqualTo("race.closed.v1");
        assertThat(outboxWriter.envelope.payload()).isInstanceOf(RaceClosedData.class);
        RaceClosedData payload = (RaceClosedData) outboxWriter.envelope.payload();
        assertThat(payload.poolIds()).containsExactly("11111111-1111-1111-1111-111111111111");
    }

    @Test
    void publishesRaceResultUsingTypedEnvelope() {
        RaceResultPublishedEvent event = new RaceResultPublishedEvent(
                UUID.randomUUID(),
                UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"),
                UUID.randomUUID(),
                4,
                "1-2-3",
                "RULE_V1",
                null,
                Instant.parse("2025-03-10T11:00:00Z"),
                new LifecycleMetadata("corr-3", null)
        );

        publisher.publishAll(List.of(event));

        assertPersisted("race", "dddddddd-dddd-dddd-dddd-dddddddddddd", KafkaTopics.EVENT_EVENTS);
        assertThat(outboxWriter.envelope.eventType()).isEqualTo("race.result.v1");
        assertThat(outboxWriter.envelope.payload()).isInstanceOf(RaceResultPublishedData.class);
    }

    @Test
    void publishesRaceCancelledUsingTypedEnvelope() {
        RaceCancelledEvent event = new RaceCancelledEvent(
                UUID.randomUUID(),
                UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff"),
                UUID.randomUUID(),
                6,
                "Weather",
                Instant.parse("2025-04-01T06:30:00Z"),
                LifecycleMetadata.empty()
        );

        publisher.publishAll(List.of(event));

        assertPersisted("race", "ffffffff-ffff-ffff-ffff-ffffffffffff", KafkaTopics.EVENT_EVENTS);
        assertThat(outboxWriter.envelope.eventType()).isEqualTo("race.abandoned.v1");
        assertThat(outboxWriter.envelope.payload()).isInstanceOf(RaceCancelledData.class);
    }

    @Test
    void persistsPoolActivatedUsingTypedEnvelope() {
        com.zero.event.domain.event.PoolActivatedEvent event = new com.zero.event.domain.event.PoolActivatedEvent(
                UUID.randomUUID(),
                UUID.fromString("99999999-8888-7777-6666-555555555555"),
                UUID.fromString("11111111-2222-3333-4444-555555555555"),
                "WIN",
                Instant.parse("2025-05-01T01:00:00Z"),
                new LifecycleMetadata("corr-pool", "cause-pool")
        );

        publisher.publishAll(List.of(event));

        assertPersisted("pool", "11111111-2222-3333-4444-555555555555", KafkaTopics.EVENT_EVENTS);
    }

    private void assertPersisted(String aggregateType, String aggregateId, String topic) {
        assertThat(outboxWriter.aggregateType).isEqualTo(aggregateType);
        assertThat(outboxWriter.aggregateId).isEqualTo(aggregateId);
        assertThat(outboxWriter.topic).isEqualTo(topic);
    }

    private static final class RecordingOutboxWriter extends OutboxEventWriter {
        private String aggregateType;
        private String aggregateId;
        private String topic;
        private EventEnvelope<?> envelope;

        RecordingOutboxWriter() {
            super(null, null, null);
        }

        @Override
        public void persist(String aggregateType, String aggregateId, String topic, EventEnvelope<?> envelope) {
            this.aggregateType = aggregateType;
            this.aggregateId = aggregateId;
            this.topic = topic;
            this.envelope = envelope;
        }
    }
}
