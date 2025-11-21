package com.zero.wallet.messaging.bet;

import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.application.schema.SchemaRegistryResolver;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class BetRegisteredConsumerTest {

    private WalletBetLifecycleHandler handler;
    private BetRegisteredConsumer consumer;

    @BeforeEach
    void setUp() {
        handler = mock(WalletBetLifecycleHandler.class);
        SchemaRegistryResolver resolver = new SchemaRegistryResolver();
        PayloadValidator payloadValidator = new PayloadValidator(resolver) {
            @Override
            public void validate(String schemaReference, Object payload) {
            }
        };
        consumer = new BetRegisteredConsumer(handler, new EnvelopeValidator(), payloadValidator);
    }

    @Test
    void forwardsPayloadToHandler() {
        BetRegisteredData payload = new BetRegisteredData(
                "bet-1",
                "ticket-1",
                "pool-1",
                "acct-1",
                BigDecimal.TEN,
                2,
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

        consumer.onMessage(envelope);

        verify(handler).onBetRegistered(payload);
    }
}
