package com.zero.settlement.messaging;

import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.settlement.domain.application.service.SettlementProcessingService;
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

class DividendDeclaredConsumerTest {

    private SettlementProcessingService processingService;
    private DividendDeclaredConsumer consumer;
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
        consumer = new DividendDeclaredConsumer(
                processingService,
                new JsonEventEnvelopeReader(objectMapper),
                new EnvelopeValidator(),
                payloadValidator
        );
    }

    @Test
    void consumesCanonicalBettingDividendDeclaredEvent() throws Exception {
        DividendDeclaredData payload = dividend("pool-1", "race-1");
        EventEnvelope<DividendDeclaredData> envelope = new EventEnvelope<>(
                "event-1",
                "betting.dividend.declared.v1",
                "v1",
                payload.declaredAt(),
                "pool-1",
                "settlement-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope));

        verify(processingService).settle(argThat((EventEnvelope<DividendDeclaredData> actual) ->
                actual != null
                        && "betting.dividend.declared.v1".equals(actual.eventType())
                        && actual.payload().poolId().equals("pool-1")));
    }

    @Test
    void ignoresLegacyDividendDeclaredEventName() throws Exception {
        DividendDeclaredData payload = dividend("pool-1", "race-1");
        EventEnvelope<DividendDeclaredData> envelope = new EventEnvelope<>(
                "event-2",
                "dividend.declared.v1",
                "v1",
                payload.declaredAt(),
                "pool-1",
                "dividend-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope));

        verifyNoInteractions(processingService);
    }

    private static DividendDeclaredData dividend(String poolId, String raceId) {
        return new DividendDeclaredData(
                poolId,
                raceId,
                Instant.parse("2025-01-06T11:00:00Z"),
                Map.of(1, BigDecimal.TEN),
                "DIVIDEND_RULE_V1",
                "HALF_UP",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0
        );
    }
}
