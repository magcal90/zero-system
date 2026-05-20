package com.zero.settlement.messaging;

import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.settlement.domain.application.service.ResultingCoordinationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class RaceResultPublishedConsumerTest {

    private ResultingCoordinationService coordinationService;
    private RaceResultPublishedConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        coordinationService = mock(ResultingCoordinationService.class);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        PayloadValidator payloadValidator = new PayloadValidator() {
            @Override
            public <T> void validate(T payload) {
                // skip schema validation for unit test
            }
        };
        consumer = new RaceResultPublishedConsumer(
                coordinationService,
                new JsonEventEnvelopeReader(objectMapper),
                new EnvelopeValidator(),
                payloadValidator
        );
    }

    @Test
    void delegatesPublishedRaceResultToCoordinator() throws Exception {
        RaceResultPublishedData payload = new RaceResultPublishedData(
                "race-1",
                List.of(new RaceRunnerResult(1, "2", false)),
                List.of(),
                Instant.parse("2025-01-02T00:00:00Z"),
                "result-v1"
        );
        EventEnvelope<RaceResultPublishedData> envelope = new EventEnvelope<>(
                "event-1",
                "race.result.published.v1",
                "v1",
                payload.publishedAt(),
                "corr-1",
                "event-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope));

        verify(coordinationService).storeRaceResult(argThat(actual ->
                actual != null && actual.raceId().equals("race-1") && actual.placings().size() == 1));
    }

    @Test
    void ignoresOtherRaceEvents() throws Exception {
        RaceResultPublishedData payload = new RaceResultPublishedData(
                "race-1",
                List.of(new RaceRunnerResult(1, "2", false)),
                List.of(),
                Instant.parse("2025-01-02T00:00:00Z"),
                "result-v1"
        );
        EventEnvelope<RaceResultPublishedData> envelope = new EventEnvelope<>(
                "event-2",
                "race.opened.v1",
                "v1",
                payload.publishedAt(),
                "corr-2",
                "event-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope));

        verifyNoInteractions(coordinationService);
    }
}
