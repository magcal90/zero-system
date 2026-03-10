package com.zero.dividend.messaging;

import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.messaging.ProtobufEventMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.dividend.domain.application.service.DividendCalculationService;
import com.zero.events.common.v1.EventMetadata;
import com.zero.events.race.v1.RaceClosed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class PoolSnapshotConsumerTest {

    private DividendCalculationService calculationService;
    private PoolSnapshotConsumer consumer;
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
        consumer = new PoolSnapshotConsumer(calculationService, envelopeMapper, envelopeValidator, payloadValidator);
    }

    @Test
    void delegatesSnapshotToCalculationService() {
        PoolSnapshotData snapshot = new PoolSnapshotData(
                "pool-123",
                "race-123",
                "WIN",
                new BigDecimal("1000.00"),
                new BigDecimal("900.00"),
                Map.of(1, new BigDecimal("900.00")),
                "CLOSED",
                Instant.parse("2025-01-01T00:00:00Z"),
                12L,
                "HKD",
                new BigDecimal("0.18")
        );
        EventEnvelope<PoolSnapshotData> envelope = new EventEnvelope<>(
                "evt-1",
                "pool.snapshot.v1",
                "v1",
                snapshot.snapshotAt(),
                snapshot.poolId(),
                "pool-service",
                snapshot
        );

        consumer.onMessage(envelopeMapper.toProto(envelope).toByteArray());

        verify(calculationService).storeSnapshot(argThat(actual ->
                "pool-123".equals(actual.poolId())
                        && "race-123".equals(actual.raceId())
                        && "CLOSED".equals(actual.state())
                        && snapshot.snapshotAt().equals(actual.snapshotAt())
                        && Long.valueOf(12L).equals(actual.totalBets())
        ));
    }

    @Test
    void ignoresUnsupportedEventTypes() {
        PoolSnapshotData snapshot = new PoolSnapshotData(
                "pool-234",
                "race-234",
                "WIN",
                new BigDecimal("1000.00"),
                new BigDecimal("900.00"),
                Map.of(2, new BigDecimal("900.00")),
                "CLOSED",
                Instant.parse("2025-02-01T00:00:00Z"),
                22L,
                "HKD",
                new BigDecimal("0.15")
        );
        EventEnvelope<PoolSnapshotData> envelope = new EventEnvelope<>(
                "evt-2",
                "pool.snapshot.unknown",
                "v1",
                snapshot.snapshotAt(),
                snapshot.poolId(),
                "pool-service",
                snapshot
        );

        consumer.onMessage(envelopeMapper.toProto(envelope).toByteArray());

        verifyNoInteractions(calculationService);
    }

    @Test
    void ignoresUnsupportedEventTypesWithoutUnpackingSnapshotPayload() {
        RaceClosed raceClosed = RaceClosed.newBuilder()
                .setRaceId("race-closed-1")
                .build();
        com.zero.events.common.v1.EventEnvelope protoEnvelope = com.zero.events.common.v1.EventEnvelope.newBuilder()
                .setMetadata(EventMetadata.newBuilder()
                        .setEventId(UUID.randomUUID().toString())
                        .setEventType("race.closed.v1")
                        .setEventVersion("v1")
                        .setSource("event-service")
                        .build())
                .setPayload(com.google.protobuf.Any.pack(raceClosed))
                .build();

        consumer.onMessage(protoEnvelope.toByteArray());

        verifyNoInteractions(calculationService);
    }

}
