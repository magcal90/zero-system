package com.zero.settlement.messaging;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceResultCorrectedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.settlement.domain.application.service.SettlementProcessingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class RaceResultCorrectedConsumerTest {

    private SettlementProcessingService processingService;
    private RaceResultCorrectedConsumer consumer;

    @BeforeEach
    void setUp() {
        processingService = mock(SettlementProcessingService.class);
        ObjectMapper objectMapper = JsonMapper.builder().findAndAddModules().build();
        consumer = new RaceResultCorrectedConsumer(
                new JsonEventEnvelopeReader(objectMapper),
                processingService
        );
    }

    @Test
    void delegatesRecognizedCorrectedResultToProcessingService() throws Exception {
        byte[] payload = correctedEventBytes("evt-corrected-1", "race.result.corrected.v1");

        consumer.onMessage(payload);

        verify(processingService).recognizeCorrectedResult(
                eq("evt-corrected-1"),
                eq("race-1"),
                eq(1),
                eq(2),
                any(Instant.class)
        );
    }

    @Test
    void duplicateCorrectedEventIsIgnored() throws Exception {
        byte[] payload = correctedEventBytes("evt-corrected-dup", "race-result-corrected");

        consumer.onMessage(payload);
        consumer.onMessage(payload);

        verify(processingService, times(1)).recognizeCorrectedResult(
                eq("evt-corrected-dup"),
                eq("race-1"),
                eq(1),
                eq(2),
                any(Instant.class)
        );
    }

    @Test
    void ignoresNonCorrectedRaceEvents() throws Exception {
        byte[] payload = correctedEventBytes("evt-other", "race.result.published.v1");

        consumer.onMessage(payload);

        verifyNoInteractions(processingService);
    }

    private static byte[] correctedEventBytes(String eventId, String eventType) throws Exception {
        ObjectMapper objectMapper = JsonMapper.builder().findAndAddModules().build();
        RaceResultCorrectedData corrected = new RaceResultCorrectedData(
                "race-1",
                1,
                2,
                java.util.List.of(new RaceRunnerResult(1, "5", false)),
                java.util.List.of(),
                Instant.parse("2025-05-01T00:00:00Z"),
                "stewards-review",
                "rules-v2"
        );
        EventEnvelope<RaceResultCorrectedData> envelope = new EventEnvelope<>(
                eventId,
                eventType,
                "v1",
                Instant.parse("2025-05-01T00:00:00Z"),
                "corr-1",
                "event-service",
                corrected
        );
        return objectMapper.writeValueAsBytes(envelope);
    }
}
