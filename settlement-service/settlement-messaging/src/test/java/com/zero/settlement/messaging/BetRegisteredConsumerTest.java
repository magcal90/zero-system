package com.zero.settlement.messaging;

import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.application.schema.SchemaRegistryResolver;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.settlement.domain.application.service.SettlementProcessingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class BetRegisteredConsumerTest {

    private SettlementProcessingService processingService;
    private BetRegisteredConsumer consumer;

    @BeforeEach
    void setUp() {
        processingService = mock(SettlementProcessingService.class);
        SchemaRegistryResolver resolver = new SchemaRegistryResolver();
        PayloadValidator payloadValidator = new PayloadValidator(resolver) {
            @Override
            public void validate(String schemaReference, Object payload) {
                // skip schema validation for unit test
            }
        };
        consumer = new BetRegisteredConsumer(processingService, new EnvelopeValidator(), payloadValidator);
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

        consumer.onMessage(envelope);

        verify(processingService).recordRegisteredBet(payload);
    }
}
