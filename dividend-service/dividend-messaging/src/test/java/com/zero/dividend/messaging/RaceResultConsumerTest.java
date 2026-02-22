package com.zero.dividend.messaging;

import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.messaging.ProtobufEventMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.dividend.domain.application.service.DividendCalculationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.mock;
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
}
