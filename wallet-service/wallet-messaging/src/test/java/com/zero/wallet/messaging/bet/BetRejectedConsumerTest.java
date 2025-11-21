package com.zero.wallet.messaging.bet;

import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.application.schema.SchemaRegistryResolver;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.bets.BetRejectedReason;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class BetRejectedConsumerTest {

    private WalletBetLifecycleHandler handler;
    private BetRejectedConsumer consumer;

    @BeforeEach
    void setUp() {
        handler = mock(WalletBetLifecycleHandler.class);
        SchemaRegistryResolver resolver = new SchemaRegistryResolver();
        PayloadValidator payloadValidator = new PayloadValidator(resolver) {
            @Override
            public void validate(String schemaReference, Object payload) {
            }
        };
        consumer = new BetRejectedConsumer(handler, new EnvelopeValidator(), payloadValidator);
    }

    @Test
    void forwardsPayloadToHandler() {
        BetRejectedData payload = new BetRejectedData(
                "bet-2",
                "ticket-2",
                "acct-2",
                "pool-2",
                BetRejectedReason.POOL_CLOSED,
                "Pool closed",
                Instant.parse("2025-01-01T00:10:00Z")
        );
        EventEnvelope<BetRejectedData> envelope = new EventEnvelope<>(
                "evt-2",
                "betting.bet.rejected.v1",
                "v1",
                payload.rejectedAt(),
                payload.betId(),
                "pool-service",
                payload
        );

        consumer.onMessage(envelope);

        verify(handler).onBetRejected(payload);
    }
}
