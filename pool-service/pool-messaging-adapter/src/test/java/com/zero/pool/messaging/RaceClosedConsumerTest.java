package com.zero.pool.messaging;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceCreatedData;
import com.zero.pool.domain.application.service.PoolLifecycleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class RaceClosedConsumerTest {

    private PoolLifecycleService lifecycleService;
    private RaceClosedConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        lifecycleService = mock(PoolLifecycleService.class);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        consumer = new RaceClosedConsumer(
                lifecycleService,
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
    void ignoresNonRaceClosedEventsWithoutInvokingLifecycle() throws Exception {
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

        consumer.onMessage(objectMapper.writeValueAsString(envelope));

        verifyNoInteractions(lifecycleService);
    }
}
