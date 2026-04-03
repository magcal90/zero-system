package com.zero.wallet.messaging.bet;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.bets.BetRejectedReason;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class BetRejectedConsumerTest {

    private WalletBetLifecycleHandler handler;
    private BetRejectedConsumer consumer;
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
        consumer = new BetRejectedConsumer(
                handler,
                new JsonEventEnvelopeReader(objectMapper),
                new EnvelopeValidator(),
                payloadValidator
        );
    }

    @Test
    void forwardsPayloadToHandler() throws Exception {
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

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        verify(handler).onBetRejected(payload);
    }
}
