package com.zero.settlement.messaging;

import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.messaging.ProtobufEventMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.settlement.domain.application.service.SettlementProcessingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class BetRegisteredConsumerTest {

    private SettlementProcessingService processingService;
    private BetRegisteredConsumer consumer;
    private ProtobufEnvelopeMapper envelopeMapper;

    @BeforeEach
    void setUp() {
        processingService = mock(SettlementProcessingService.class);
        PayloadValidator payloadValidator = new PayloadValidator() {
            @Override
            public <T> void validate(T payload) {
                // skip schema validation for unit test
            }
        };
        envelopeMapper = new ProtobufEnvelopeMapper(new ProtobufEventMapper());
        consumer = new BetRegisteredConsumer(processingService, envelopeMapper, new EnvelopeValidator(), payloadValidator);
    }

    @Test
    void delegatesToProcessingService() {
        BetRegisteredData payload = new BetRegisteredData(
                "bet-1",
                "ticket-1",
                "pool-1",
                "acct-1",
                BigDecimal.TEN,
                3,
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
                payload.betId(),
                "pool-service",
                payload
        );

        consumer.onMessage(envelopeMapper.toProto(envelope).toByteArray());

        verify(processingService).recordRegisteredBet(argThat(actual ->
                actual != null
                        && actual.betId().equals(payload.betId())
                        && actual.ticketId().equals(payload.ticketId())
                        && actual.poolId().equals(payload.poolId())
                        && actual.accountId().equals(payload.accountId())
                        && actual.stake().compareTo(payload.stake()) == 0
                        && actual.selectionIndex() == payload.selectionIndex()
                        && actual.poolTotal().compareTo(payload.poolTotal()) == 0
                        && actual.selectionTotal().compareTo(payload.selectionTotal()) == 0
                        && actual.currency().equals(payload.currency())
                        && actual.registeredAt().equals(payload.registeredAt())));
    }
}
