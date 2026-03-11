package com.zero.settlement.messaging;

import com.google.protobuf.Any;
import com.google.protobuf.Timestamp;
import com.zero.events.common.v1.EventMetadata;
import com.zero.events.race.v1.RaceResultCorrected;
import com.zero.settlement.domain.application.service.SettlementProcessingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
        consumer = new RaceResultCorrectedConsumer(processingService);
    }

    @Test
    void delegatesRecognizedCorrectedResultToProcessingService() {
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
    void duplicateCorrectedEventIsIgnored() {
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
    void ignoresNonCorrectedRaceEvents() {
        byte[] payload = correctedEventBytes("evt-other", "race.result.published.v1");

        consumer.onMessage(payload);

        verifyNoInteractions(processingService);
    }

    private static byte[] correctedEventBytes(String eventId, String eventType) {
        RaceResultCorrected corrected = RaceResultCorrected.newBuilder()
                .setRaceId("race-1")
                .setPreviousResultVersion(1)
                .setCorrectedResultVersion(2)
                .setCorrectedAt(Timestamp.newBuilder().setSeconds(1746057600).build())
                .setCorrectionReason("stewards-review")
                .setRuleVersion("rules-v2")
                .build();

        com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.newBuilder()
                .setMetadata(EventMetadata.newBuilder()
                        .setEventId(eventId)
                        .setEventType(eventType)
                        .setEventVersion("v1")
                        .setOccurredAt(Timestamp.newBuilder().setSeconds(1746057600).build())
                        .setCorrelationId("corr-1")
                        .setSource("event-service")
                        .build())
                .setPayload(Any.pack(corrected))
                .build();
        return proto.toByteArray();
    }
}
