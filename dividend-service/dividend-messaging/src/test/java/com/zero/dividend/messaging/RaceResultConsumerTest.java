package com.zero.dividend.messaging;

import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.messaging.ProtobufEventMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.events.common.v1.EventMetadata;
import com.zero.events.race.v1.RaceOpened;
import com.zero.events.race.v1.RaceResultCorrected;
import com.google.protobuf.Any;
import com.google.protobuf.Timestamp;
import com.zero.dividend.domain.application.service.DividendCalculationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class RaceResultConsumerTest {

    private DividendCalculationService calculationService;
    private RaceResultConsumer consumer;
    private ProtobufEnvelopeMapper envelopeMapper;

    @BeforeEach
    void setUp() {
        calculationService = mock(DividendCalculationService.class);
        envelopeMapper = new ProtobufEnvelopeMapper(new ProtobufEventMapper());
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
        consumer = new RaceResultConsumer(calculationService, envelopeMapper, envelopeValidator, payloadValidator);
    }

    @Test
    void delegatesRaceResultToCalculationService() {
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

        consumer.onMessage(envelopeMapper.toProto(envelope).toByteArray());

        verify(calculationService).handleRaceResult(payload);
    }

    @Test
    void ignoresUnsupportedEvents() {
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

        consumer.onMessage(envelopeMapper.toProto(envelope).toByteArray());

        verifyNoInteractions(calculationService);
    }

    @Test
    void acceptsLegacyRaceResultEventTypeForCompatibility() {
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

        consumer.onMessage(envelopeMapper.toProto(envelope).toByteArray());

        verify(calculationService, times(1)).handleRaceResult(payload);
    }

    @Test
    void recognizesCorrectedResultEventAndKeepsProcessingGated() {
        byte[] payload = correctedEventBytes("evt-corrected-1");

        consumer.onMessage(payload);
        consumer.onMessage(payload);

        verifyNoInteractions(calculationService);
    }

    @Test
    void ignoresNonResultRaceEventsWithoutDeserializationFailure() {
        RaceOpened opened = RaceOpened.newBuilder()
                .setRaceId("race-100")
                .setMeetingId("meeting-100")
                .setRaceNumber(1)
                .setOpenedAt(Timestamp.newBuilder().setSeconds(1746057600).build())
                .build();
        com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.newBuilder()
                .setMetadata(EventMetadata.newBuilder()
                        .setEventId("evt-opened-1")
                        .setEventType("race.opened.v1")
                        .setEventVersion("v1")
                        .setOccurredAt(Timestamp.newBuilder().setSeconds(1746057600).build())
                        .setCorrelationId("corr-opened-1")
                        .setSource("event-service")
                        .build())
                .setPayload(Any.pack(opened))
                .build();

        consumer.onMessage(proto.toByteArray());

        verifyNoInteractions(calculationService);
    }

    private static byte[] correctedEventBytes(String eventId) {
        RaceResultCorrected corrected = RaceResultCorrected.newBuilder()
                .setRaceId("race-100")
                .setPreviousResultVersion(1)
                .setCorrectedResultVersion(2)
                .addPlacings(com.zero.events.race.v1.RaceRunnerResult.newBuilder()
                        .setPosition(1)
                        .setRunnerNumber("5")
                        .setDeadHeat(false)
                        .build())
                .setCorrectedAt(Timestamp.newBuilder().setSeconds(1746057600).build())
                .setCorrectionReason("stewards-review")
                .setRuleVersion("rules-v2")
                .build();

        com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.newBuilder()
                .setMetadata(EventMetadata.newBuilder()
                        .setEventId(eventId)
                        .setEventType("race.result.corrected.v1")
                        .setEventVersion("v1")
                        .setOccurredAt(Timestamp.newBuilder().setSeconds(1746057600).build())
                        .setCorrelationId("corr-corrected-1")
                        .setSource("event-service")
                        .build())
                .setPayload(Any.pack(corrected))
                .build();
        return proto.toByteArray();
    }
}
