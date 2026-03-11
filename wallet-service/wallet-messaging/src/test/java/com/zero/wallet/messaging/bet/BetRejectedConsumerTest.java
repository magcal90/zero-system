package com.zero.wallet.messaging.bet;

import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.bets.BetRejectedReason;
import com.zero.events.common.v1.EventMetadata;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

class BetRejectedConsumerTest {

    private WalletBetLifecycleHandler handler;
    private BetRejectedConsumer consumer;
    private ProtobufEnvelopeMapper envelopeMapper;

    @BeforeEach
    void setUp() {
        handler = mock(WalletBetLifecycleHandler.class);
        envelopeMapper = mock(ProtobufEnvelopeMapper.class);
        PayloadValidator payloadValidator = new PayloadValidator() {
            @Override
            public <T> void validate(T payload) {
            }
        };
        consumer = new BetRejectedConsumer(handler, envelopeMapper, new EnvelopeValidator(), payloadValidator);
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

        when(envelopeMapper.fromProto(any(com.zero.events.common.v1.EventEnvelope.class), any()))
                .thenAnswer(invocation -> envelope);

        consumer.onMessage(protoEnvelope("betting.bet.rejected.v1"));

        verify(handler).onBetRejected(payload);
    }

    private byte[] protoEnvelope(String eventType) {
        return com.zero.events.common.v1.EventEnvelope.newBuilder()
                .setMetadata(EventMetadata.newBuilder()
                        .setEventId("evt-2")
                        .setEventType(eventType)
                        .setEventVersion("v1")
                        .setOccurredAt(com.google.protobuf.Timestamp.newBuilder().setSeconds(1).build())
                        .setCorrelationId("bet-2")
                        .setSource("pool-service")
                        .build())
                .build()
                .toByteArray();
    }
}
