package com.zero.settlement.messaging;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.pool.PoolTotalsUpdatedData;
import com.zero.settlement.domain.application.service.SettlementProcessingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class BetRegisteredConsumerTest {

    private SettlementProcessingService processingService;
    private BetRegisteredConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        processingService = mock(SettlementProcessingService.class);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        PayloadValidator payloadValidator = new PayloadValidator() {
            @Override
            public <T> void validate(T payload) {
                // skip schema validation for unit test
            }
        };
        consumer = new BetRegisteredConsumer(
                processingService,
                new JsonEventEnvelopeReader(objectMapper),
                new EnvelopeValidator(),
                payloadValidator
        );
    }

    @Test
    void delegatesToProcessingService() throws Exception {
        BetRegisteredData payload = new BetRegisteredData(
                "bet-1",
                "ticket-1",
                "pool-1",
                "acct-1",
                BigDecimal.TEN,
                3,
                "WIN:3",
                new BigDecimal("100.00"),
                new BigDecimal("40.00"),
                "HKD",
                Instant.parse("2025-01-02T00:00:00Z")
        );
        EventEnvelope<BetRegisteredData> envelope = new EventEnvelope<>(
                "event-1",
                "betting.bet.registered.v1",
                "v1",
                payload.registeredAt(),
                "corr-registered-1",
                "pool-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope));

        verify(processingService).recordRegisteredBet(argThat(actual ->
                actual != null
                        && actual.betId().equals(payload.betId())
                        && actual.ticketId().equals(payload.ticketId())
                        && actual.poolId().equals(payload.poolId())
                        && actual.accountId().equals(payload.accountId())
                        && actual.stake().compareTo(payload.stake()) == 0
                        && "WIN:3".equals(actual.selectionKey())
                        && actual.selectionMask1() == 4L
                        && actual.poolTotal().compareTo(payload.poolTotal()) == 0
                        && actual.selectionTotal().compareTo(payload.selectionTotal()) == 0
                        && actual.currency().equals(payload.currency())
                        && actual.registeredAt().equals(payload.registeredAt())), eq("corr-registered-1"));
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
                "corr-pool-1",
                "pool-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope));

        verifyNoInteractions(processingService);
    }

    @Test
    void ignoresBetRegisteredWithoutCanonicalSelectionIdentity() throws Exception {
        BetRegisteredData payload = new BetRegisteredData(
                "bet-invalid-1",
                "ticket-invalid-1",
                "pool-1",
                "acct-1",
                BigDecimal.TEN,
                -1,
                null,
                0L,
                0L,
                0L,
                0L,
                new BigDecimal("100.00"),
                new BigDecimal("40.00"),
                "HKD",
                Instant.parse("2025-01-02T00:00:00Z")
        );
        EventEnvelope<BetRegisteredData> envelope = new EventEnvelope<>(
                "event-invalid-1",
                "betting.bet.registered.v1",
                "v1",
                payload.registeredAt(),
                "corr-invalid-1",
                "pool-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope));

        verifyNoInteractions(processingService);
    }
}
