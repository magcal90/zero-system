package com.zero.onlinesale.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.OnlineSaleBetPlacementRequestedData;
import com.zero.infrastructure.outbox.OutboxEventWriter;
import com.zero.onlinesale.domain.model.OnlineSaleReceipt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class OutboxPublishingOnlineSaleEventPublisherTest {

    private OutboxEventWriter outboxEventWriter;
    private OutboxPublishingOnlineSaleEventPublisher publisher;

    @BeforeEach
    void setUp() {
        outboxEventWriter = mock(OutboxEventWriter.class);
        publisher = new OutboxPublishingOnlineSaleEventPublisher(outboxEventWriter);
    }

    @Test
    void publishesOnlineSaleEventWithRequestCorrelationIdentity() {
        OnlineSaleReceipt receipt = new OnlineSaleReceipt(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                "sale-req-evt-1",
                "sale-req-evt-1",
                "acct-evt-1",
                "SHA-TIN-2026-04-23",
                3,
                "WIN",
                new BigDecimal("120.50"),
                "HKD",
                List.of(7),
                "PLACED",
                Instant.parse("2026-04-23T00:00:00Z")
        );

        publisher.publishSubmitted(receipt);

        ArgumentCaptor<EventEnvelope> envelopeCaptor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxEventWriter).persist(
                eq("online-sale"),
                eq("11111111-1111-1111-1111-111111111111"),
                eq(KafkaTopics.WAGERING_COMMANDS),
                envelopeCaptor.capture()
        );

        EventEnvelope<?> envelope = envelopeCaptor.getValue();
        assertThat(envelope.eventType()).isEqualTo("online-sale.bet-placement-requested.v1");
        assertThat(envelope.correlationId()).isEqualTo("sale-req-evt-1");
        assertThat(envelope.partitionKey()).hasValue("sale-req-evt-1");

        OnlineSaleBetPlacementRequestedData payload = (OnlineSaleBetPlacementRequestedData) envelope.payload();
        assertThat(payload.saleId()).isEqualTo("11111111-1111-1111-1111-111111111111");
        assertThat(payload.requestId()).isEqualTo("sale-req-evt-1");
        assertThat(payload.customerId()).isEqualTo("acct-evt-1");
    }
}
