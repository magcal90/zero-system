package com.zero.event.messaging.publisher;

import com.zero.common.application.messaging.KafkaEventPublisher;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaRaceEventPublisherTest {

    private RecordingKafkaEventPublisher recordingPublisher;
    private KafkaRaceEventPublisher publisher;

    @BeforeEach
    void setUp() {
        recordingPublisher = new RecordingKafkaEventPublisher();
        publisher = new KafkaRaceEventPublisher(recordingPublisher);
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

        assertThat(recordingPublisher.topic).isEqualTo(KafkaTopics.EVENT_EVENTS);
        assertThat(recordingPublisher.envelope).isNotNull();
        assertThat(recordingPublisher.envelope.eventType()).isEqualTo("race.opened.v1");
        assertThat(recordingPublisher.envelope.partitionKey()).hasValue("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        assertThat(recordingPublisher.envelope.payload()).isInstanceOf(RaceOpenedData.class);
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

        assertThat(recordingPublisher.topic).isEqualTo(KafkaTopics.EVENT_EVENTS);
        assertThat(recordingPublisher.envelope.eventType()).isEqualTo("race.created.v1");
        assertThat(recordingPublisher.envelope.payload()).isInstanceOf(RaceCreatedData.class);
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

        assertThat(recordingPublisher.topic).isEqualTo(KafkaTopics.EVENT_EVENTS);
        assertThat(recordingPublisher.envelope.eventType()).isEqualTo("race.closed.v1");
        assertThat(recordingPublisher.envelope.payload()).isInstanceOf(RaceClosedData.class);
        RaceClosedData payload = (RaceClosedData) recordingPublisher.envelope.payload();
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

        assertThat(recordingPublisher.topic).isEqualTo(KafkaTopics.EVENT_EVENTS);
        assertThat(recordingPublisher.envelope.eventType()).isEqualTo("race.result.v1");
        assertThat(recordingPublisher.envelope.payload()).isInstanceOf(RaceResultPublishedData.class);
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

        assertThat(recordingPublisher.topic).isEqualTo(KafkaTopics.EVENT_EVENTS);
        assertThat(recordingPublisher.envelope.eventType()).isEqualTo("race.abandoned.v1");
        assertThat(recordingPublisher.envelope.payload()).isInstanceOf(RaceCancelledData.class);
    }

    private static final class RecordingKafkaEventPublisher extends KafkaEventPublisher {
        private String topic;
        private EventEnvelope<?> envelope;

        RecordingKafkaEventPublisher() {
            super(null, null);
        }

        @Override
        public <T> void publish(String topic, EventEnvelope<T> envelope) {
            this.topic = topic;
            this.envelope = envelope;
        }
    }
}
