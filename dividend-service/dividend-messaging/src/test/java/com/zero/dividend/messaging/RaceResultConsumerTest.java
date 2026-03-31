package com.zero.dividend.messaging;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceResultCorrectedData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.dividend.domain.application.service.DividendCalculationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class RaceResultConsumerTest {

    private DividendCalculationService calculationService;
    private RaceResultConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        calculationService = mock(DividendCalculationService.class);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        PayloadValidator payloadValidator = new PayloadValidator() {
            @Override
            public <T> void validate(T payload) {
                // no-op for unit test
            }
        };
        EnvelopeValidator envelopeValidator = new EnvelopeValidator() {
            @Override
            public void validate(EventEnvelope<?> envelope) {
                // no-op for unit test
            }
        };
        consumer = new RaceResultConsumer(
                calculationService,
                new JsonEventEnvelopeReader(objectMapper),
                envelopeValidator,
                payloadValidator
        );
    }

    @Test
    void delegatesRaceResultToCalculationService() throws Exception {
        RaceResultPublishedData payload = new RaceResultPublishedData(
                "race-999",
                List.of(new RaceRunnerResult(1, "3", false)),
                List.of("6"),
                Instant.parse("2025-03-01T10:00:00Z"),
                "rules-v2"
        );
        EventEnvelope<RaceResultPublishedData> envelope = new EventEnvelope<>(
                "evt-3",
                "race.result.published.v1",
                "v1",
                payload.publishedAt(),
                payload.raceId(),
                "event-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        verify(calculationService).handleRaceResult(argThat((EventEnvelope<RaceResultPublishedData> actual) ->
                actual != null
                        && "evt-3".equals(actual.eventId())
                        && "race.result.published.v1".equals(actual.eventType())
                        && payload.raceId().equals(actual.payload().raceId())
        ));
    }

    @Test
    void ignoresUnsupportedEvents() throws Exception {
        RaceResultPublishedData payload = new RaceResultPublishedData(
                "race-888",
                List.of(new RaceRunnerResult(1, "7", false)),
                List.of(),
                Instant.parse("2025-04-01T10:00:00Z"),
                "rules-v2"
        );
        EventEnvelope<RaceResultPublishedData> envelope = new EventEnvelope<>(
                "evt-4",
                "race.result.updated",
                "v1",
                payload.publishedAt(),
                payload.raceId(),
                "event-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        verifyNoInteractions(calculationService);
    }

    @Test
    void acceptsLegacyRaceResultEventTypeForCompatibility() throws Exception {
        RaceResultPublishedData payload = new RaceResultPublishedData(
                "race-777",
                List.of(new RaceRunnerResult(1, "5", false)),
                List.of(),
                Instant.parse("2025-04-02T10:00:00Z"),
                "rules-v2"
        );
        EventEnvelope<RaceResultPublishedData> envelope = new EventEnvelope<>(
                "evt-5",
                "race.result.v1",
                "v1",
                payload.publishedAt(),
                payload.raceId(),
                "event-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        verify(calculationService, times(1)).handleRaceResult(argThat((EventEnvelope<RaceResultPublishedData> actual) ->
                actual != null
                        && "evt-5".equals(actual.eventId())
                        && "race.result.v1".equals(actual.eventType())
                        && payload.raceId().equals(actual.payload().raceId())
        ));
    }

    @Test
    void recognizesCorrectedResultEventAndKeepsProcessingGated() throws Exception {
        byte[] payload = correctedEventBytes("evt-corrected-1");

        consumer.onMessage(payload);
        consumer.onMessage(payload);

        verifyNoInteractions(calculationService);
    }

    @Test
    void ignoresNonResultRaceEventsWithoutDeserializationFailure() throws Exception {
        EventEnvelope<java.util.Map<String, Object>> envelope = new EventEnvelope<>(
                "evt-opened-1",
                "race.opened.v1",
                "v1",
                Instant.parse("2025-05-01T00:00:00Z"),
                "corr-opened-1",
                "event-service",
                java.util.Map.of("raceId", "race-100", "meetingId", "meeting-100", "raceNumber", 1)
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        verifyNoInteractions(calculationService);
    }

    private byte[] correctedEventBytes(String eventId) throws Exception {
        RaceResultCorrectedData corrected = new RaceResultCorrectedData(
                "race-100",
                1,
                2,
                List.of(new RaceRunnerResult(1, "5", false)),
                List.of(),
                Instant.parse("2025-05-01T00:00:00Z"),
                "stewards-review",
                "rules-v2"
        );

        EventEnvelope<RaceResultCorrectedData> envelope = new EventEnvelope<>(
                eventId,
                "race.result.corrected.v1",
                "v1",
                Instant.parse("2025-05-01T00:00:00Z"),
                "corr-corrected-1",
                "event-service",
                corrected
        );
        return objectMapper.writeValueAsBytes(envelope);
    }
}
