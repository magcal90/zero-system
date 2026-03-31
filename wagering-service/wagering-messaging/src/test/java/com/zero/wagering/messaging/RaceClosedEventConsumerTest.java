package com.zero.wagering.messaging;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceCreatedData;
import com.zero.wagering.domain.application.service.PoolAvailabilitySnapshotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RaceClosedEventConsumerTest {

    private PoolStateProjection projection;
    private RaceClosedEventConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        PoolAvailabilitySnapshotRepository snapshotRepository = mock(PoolAvailabilitySnapshotRepository.class);
        projection = new PoolStateProjection(snapshotRepository);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        consumer = new RaceClosedEventConsumer(
                projection,
                new JsonEventEnvelopeReader(objectMapper),
                new EnvelopeValidator(),
                new PayloadValidator() {
                    @Override
                    public <T> void validate(T payload) {
                        // no-op for unit test
                    }
                }
        );
    }

    @Test
    void ignoresNonRaceClosedEventsWithoutFailingDeserialization() throws Exception {
        RaceCreatedData payload = new RaceCreatedData(
                "race-1",
                "meeting-1",
                1,
                Instant.parse("2026-03-14T10:00:00Z"),
                "meeting",
                "venue",
                Instant.parse("2026-03-14T09:00:00Z")
        );
        EventEnvelope<RaceCreatedData> envelope = new EventEnvelope<>(
                "event-1",
                "race.created.v1",
                "v1",
                Instant.parse("2026-03-14T09:00:00Z"),
                "corr-1",
                "event-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(projection.getAvailability("pool-1")).isNull();
    }
}
