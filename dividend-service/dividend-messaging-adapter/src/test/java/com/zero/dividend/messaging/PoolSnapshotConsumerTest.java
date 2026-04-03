package com.zero.dividend.messaging;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.dividend.domain.application.service.DividendCalculationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class PoolSnapshotConsumerTest {

    private DividendCalculationService calculationService;
    private PoolSnapshotConsumer consumer;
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
        consumer = new PoolSnapshotConsumer(
                calculationService,
                new JsonEventEnvelopeReader(objectMapper),
                envelopeValidator,
                payloadValidator
        );
    }

    @Test
    void delegatesSnapshotToCalculationService() throws Exception {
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

        consumer.onMessage(objectMapper.writeValueAsString(envelope));

        verify(calculationService).storeSnapshot(argThat((EventEnvelope<PoolSnapshotData> actual) ->
                actual != null
                        && "evt-1".equals(actual.eventId())
                        && "pool.snapshot.v1".equals(actual.eventType())
                        && "pool-123".equals(actual.payload().poolId())
                        && "race-123".equals(actual.payload().raceId())
                        && "CLOSED".equals(actual.payload().state())
                        && snapshot.snapshotAt().equals(actual.payload().snapshotAt())
                        && Long.valueOf(12L).equals(actual.payload().totalBets())
        ));
    }

    @Test
    void ignoresUnsupportedEventTypes() throws Exception {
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

        consumer.onMessage(objectMapper.writeValueAsString(envelope));

        verifyNoInteractions(calculationService);
    }

    @Test
    void ignoresUnsupportedEventTypesWithoutUnpackingSnapshotPayload() throws Exception {
        EventEnvelope<Map<String, String>> envelope = new EventEnvelope<>(
                "evt-ignored-1",
                "race.closed.v1",
                "v1",
                Instant.parse("2025-03-01T00:00:00Z"),
                "race-closed-1",
                "event-service",
                Map.of("raceId", "race-closed-1")
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope));

        verifyNoInteractions(calculationService);
    }

}
