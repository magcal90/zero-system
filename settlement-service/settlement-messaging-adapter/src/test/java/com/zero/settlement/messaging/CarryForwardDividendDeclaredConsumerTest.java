package com.zero.settlement.messaging;

import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.dividend.CarryForwardDividendDeclaredData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardPostDeclarationOrchestrator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class CarryForwardDividendDeclaredConsumerTest {

    private CarryForwardPostDeclarationOrchestrator orchestrator;
    private CarryForwardDividendDeclaredConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        orchestrator = mock(CarryForwardPostDeclarationOrchestrator.class);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        consumer = new CarryForwardDividendDeclaredConsumer(new JsonEventEnvelopeReader(objectMapper), orchestrator);
    }

    @Test
    void dispatchesCarryForwardDividendDeclaredEventToOrchestrator() throws Exception {
        CarryForwardDividendDeclaredData payload = new CarryForwardDividendDeclaredData(
                "div-1",
                "race-1",
                "QUARTET",
                new BigDecimal("1050.00"),
                Instant.parse("2026-07-13T10:00:00Z")
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope(
                "event-1",
                "settlement.carry-forward.dividend-declared.v1",
                payload,
                payload.declaredAt()
        )));

        ArgumentCaptor<CarryForwardDividendDeclaredData> captor =
                ArgumentCaptor.forClass(CarryForwardDividendDeclaredData.class);
        verify(orchestrator).process(captor.capture());
        org.assertj.core.api.SoftAssertions.assertSoftly(softly -> {
            softly.assertThat(captor.getValue().sourceDividendDeclarationId()).isEqualTo("div-1");
            softly.assertThat(captor.getValue().sourceRaceId()).isEqualTo("race-1");
            softly.assertThat(captor.getValue().poolType()).isEqualTo("QUARTET");
            softly.assertThat(captor.getValue().carryForwardAmount()).isEqualByComparingTo("1050.00");
        });
    }

    @Test
    void ignoresOrdinaryDividendDeclaredEvents() throws Exception {
        DividendDeclaredData payload = new DividendDeclaredData(
                "pool-1",
                "race-1",
                Instant.parse("2026-07-13T10:00:00Z"),
                java.util.Map.of(1, BigDecimal.TEN),
                "rule",
                "TRUNCATE",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0
        );

        consumer.onMessage(objectMapper.writeValueAsString(envelope(
                "event-2",
                "betting.dividend.declared.v1",
                payload,
                payload.declaredAt()
        )));

        verify(orchestrator, never()).process(any());
    }

    private <T> EventEnvelope<T> envelope(String eventId, String eventType, T payload, Instant occurredAt) {
        return new EventEnvelope<>(eventId, eventType, "v1", occurredAt, "corr-1", "settlement-service", payload);
    }
}
