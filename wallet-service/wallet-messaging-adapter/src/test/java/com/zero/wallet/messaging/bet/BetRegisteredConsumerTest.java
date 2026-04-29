package com.zero.wallet.messaging.bet;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;

class BetRegisteredConsumerTest {

    private WalletBetLifecycleHandler handler;
    private BetRegisteredConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        handler = mock(WalletBetLifecycleHandler.class);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        PayloadValidator payloadValidator = new PayloadValidator() {
            @Override
            public <T> void validate(T payload) {
            }
        };
        consumer = new BetRegisteredConsumer(
                handler,
                new JsonEventEnvelopeReader(objectMapper),
                new EnvelopeValidator(),
                payloadValidator
        );
    }

    @Test
    void forwardsPayloadToHandler() throws Exception {
        BetRegisteredData payload = new BetRegisteredData(
                "bet-1",
                "ticket-1",
                "pool-1",
                "acct-1",
                BigDecimal.TEN,
                2,
                "WIN:2",
                new BigDecimal("100.00"),
                new BigDecimal("40.00"),
                "HKD",
                Instant.parse("2025-01-01T00:00:00Z")
        );
        EventEnvelope<BetRegisteredData> envelope = new EventEnvelope<>(
                "evt-1",
                "betting.bet.registered.v1",
                "v1",
                payload.registeredAt(),
                payload.betId(),
                "pool-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        verify(handler).onBetRegistered(argThat(actual ->
                actual != null
                        && actual.betId().equals(payload.betId())
                        && actual.ticketId().equals(payload.ticketId())
                        && actual.poolId().equals(payload.poolId())
                        && actual.accountId().equals(payload.accountId())
                        && actual.stake().compareTo(payload.stake()) == 0
                        && "WIN:2".equals(actual.selectionKey())
                        && actual.selectionMask1() == 2L
                        && actual.poolTotal().compareTo(payload.poolTotal()) == 0
                        && actual.selectionTotal().compareTo(payload.selectionTotal()) == 0
                        && actual.currency().equals(payload.currency())
                        && actual.registeredAt().equals(payload.registeredAt())));
    }

    @Test
    void ignoresUnrelatedPoolEventsWithoutBindingBetPayload() throws Exception {
        EventEnvelope<Map<String, Object>> envelope = new EventEnvelope<>(
                "evt-ignored",
                "pool.updated.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:00Z"),
                "pool-1",
                "pool-service",
                Map.of("poolId", "pool-1", "totalStake", 10.0)
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        verifyNoInteractions(handler);
    }
}
