package com.zero.settlement.messaging;

import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.pool.PoolTotalsUpdatedData;
import com.zero.settlement.domain.application.service.ResultingCoordinationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class PoolSnapshotConsumerTest {

    private ResultingCoordinationService coordinationService;
    private PoolSnapshotConsumer consumer;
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
        consumer = new PoolSnapshotConsumer(
                coordinationService,
                new JsonEventEnvelopeReader(objectMapper),
                new EnvelopeValidator(),
                payloadValidator
        );
    }

    @Test
    void delegatesPoolSnapshotToCoordinator() throws Exception {
        PoolSnapshotData payload = snapshot("pool-1", "race-1");
        EventEnvelope<PoolSnapshotData> envelope = new EventEnvelope<>(
                "event-1",
                "pool.snapshot.v1",
                "v1",
                payload.snapshotAt(),
                "corr-1",
                "pool-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope));

        verify(coordinationService).storeSnapshot(argThat(actual ->
                actual != null && actual.poolId().equals("pool-1") && actual.raceId().equals("race-1")));
    }

    @Test
    void ignoresOtherPoolEvents() throws Exception {
        PoolTotalsUpdatedData payload = new PoolTotalsUpdatedData(
                "pool-1",
                "WIN",
                new BigDecimal("100.00"),
                new BigDecimal("82.00"),
                Map.of("1", new BigDecimal("50.00")),
                "HKD",
                Instant.parse("2025-01-02T00:00:00Z")
        );
        EventEnvelope<PoolTotalsUpdatedData> envelope = new EventEnvelope<>(
                "event-2",
                "pool.totals.updated.v1",
                "v1",
                payload.updatedAt(),
                "corr-2",
                "pool-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope));

        verifyNoInteractions(coordinationService);
    }

    private PoolSnapshotData snapshot(String poolId, String raceId) {
        return new PoolSnapshotData(
                poolId,
                raceId,
                "WIN",
                new BigDecimal("100.00"),
                new BigDecimal("82.00"),
                Map.of(1, new BigDecimal("50.00")),
                "CLOSED",
                Instant.parse("2025-01-02T00:00:00Z"),
                1L,
                "HKD",
                BigDecimal.ZERO
        );
    }
}
