package com.zero.wagering.messaging;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.OnlineSaleBetPlacementRequestedData;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class OnlineSaleBetPlacementRequestedConsumerTest {

    private PlaceBetApplicationService placeBetApplicationService;
    private OnlineSaleBetPlacementRequestedConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        placeBetApplicationService = mock(PlaceBetApplicationService.class);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        consumer = new OnlineSaleBetPlacementRequestedConsumer(new JsonEventEnvelopeReader(objectMapper), placeBetApplicationService);
    }

    @Test
    void consumesOnlineSalePlacementRequest() throws Exception {
        OnlineSaleBetPlacementRequestedData payload = new OnlineSaleBetPlacementRequestedData(
                "sale-1",
                "sale-req-1",
                "acct-1",
                "SHA-TIN-2026-04-22",
                3,
                "WIN",
                new BigDecimal("120.50"),
                "HKD",
                List.of(7),
                "PLACED",
                Instant.parse("2026-04-22T00:00:00Z")
        );

        EventEnvelope<OnlineSaleBetPlacementRequestedData> envelope = EventEnvelope
                .<OnlineSaleBetPlacementRequestedData>builder(
                        "event-sale-1",
                        "online-sale.bet-placement-requested.v1",
                        "v1",
                        Instant.parse("2026-04-22T00:00:00Z"),
                        "online-sale-service",
                        payload)
                .correlationId("sale-1")
                .partitionKey("sale-1")
                .producedAt(Instant.parse("2026-04-22T00:00:00Z"))
                .build();

        byte[] message = objectMapper.writeValueAsBytes(envelope);
        consumer.onMessage(message, new ConsumerRecord<>("zero.wagering.cmd.v1", 0, 0L, null, message));

        ArgumentCaptor<com.zero.wagering.domain.application.service.PlaceBetCommand> captor =
                ArgumentCaptor.forClass(com.zero.wagering.domain.application.service.PlaceBetCommand.class);
        verify(placeBetApplicationService).placeBet(captor.capture());

        com.zero.wagering.domain.application.service.PlaceBetCommand command = captor.getValue();
        assertThat(command.accountId()).isEqualTo("acct-1");
        assertThat(command.requestId()).isEqualTo("sale-req-1");
        assertThat(command.correlationId()).isEqualTo("sale-req-1");
        assertThat(command.currency()).isEqualTo("HKD");
        assertThat(command.bets()).hasSize(1);
        assertThat(command.bets().getFirst().poolId()).isEqualTo("WIN");
        assertThat(command.bets().getFirst().totalStake()).isEqualByComparingTo(new BigDecimal("120.50"));
    }

    @Test
    void duplicateDeliveryKeepsStableRequestIdentityForDownstreamIdempotency() throws Exception {
        OnlineSaleBetPlacementRequestedData payload = new OnlineSaleBetPlacementRequestedData(
                "sale-dup-1",
                "sale-req-dup-1",
                "acct-dup-1",
                "SHA-TIN-2026-04-22",
                5,
                "WIN",
                new BigDecimal("42.00"),
                "HKD",
                List.of(4),
                "PLACED",
                Instant.parse("2026-04-22T00:00:00Z")
        );

        EventEnvelope<OnlineSaleBetPlacementRequestedData> envelope = EventEnvelope
                .<OnlineSaleBetPlacementRequestedData>builder(
                        "event-sale-dup-1",
                        "online-sale.bet-placement-requested.v1",
                        "v1",
                        Instant.parse("2026-04-22T00:00:00Z"),
                        "online-sale-service",
                        payload)
                .correlationId("sale-dup-1")
                .partitionKey("sale-dup-1")
                .producedAt(Instant.parse("2026-04-22T00:00:00Z"))
                .build();

        byte[] message = objectMapper.writeValueAsBytes(envelope);
        ConsumerRecord<String, byte[]> record = new ConsumerRecord<>("zero.wagering.cmd.v1", 0, 0L, null, message);
        consumer.onMessage(message, record);
        consumer.onMessage(message, record);

        ArgumentCaptor<com.zero.wagering.domain.application.service.PlaceBetCommand> captor =
                ArgumentCaptor.forClass(com.zero.wagering.domain.application.service.PlaceBetCommand.class);
        verify(placeBetApplicationService, times(2)).placeBet(captor.capture());

        List<com.zero.wagering.domain.application.service.PlaceBetCommand> commands = captor.getAllValues();
        assertThat(commands).hasSize(2);
        assertThat(commands.get(0).requestId()).isEqualTo("sale-req-dup-1");
        assertThat(commands.get(1).requestId()).isEqualTo("sale-req-dup-1");
        assertThat(commands.get(0).correlationId()).isEqualTo("sale-req-dup-1");
        assertThat(commands.get(1).correlationId()).isEqualTo("sale-req-dup-1");
        assertThat(commands.get(0).ticketId()).isEqualTo("online-sale-dup-1");
        assertThat(commands.get(1).ticketId()).isEqualTo("online-sale-dup-1");
    }

    @Test
    void fallsBackToSaleIdWhenLegacyEventHasBlankRequestId() throws Exception {
        OnlineSaleBetPlacementRequestedData payload = new OnlineSaleBetPlacementRequestedData(
                "sale-legacy-1",
                " ",
                "acct-legacy-1",
                "SHA-TIN-2026-04-22",
                6,
                "WIN",
                new BigDecimal("25.00"),
                "HKD",
                List.of(5),
                "PLACED",
                Instant.parse("2026-04-22T00:00:00Z")
        );

        EventEnvelope<OnlineSaleBetPlacementRequestedData> envelope = EventEnvelope
                .<OnlineSaleBetPlacementRequestedData>builder(
                        "event-sale-legacy-1",
                        "online-sale.bet-placement-requested.v1",
                        "v1",
                        Instant.parse("2026-04-22T00:00:00Z"),
                        "online-sale-service",
                        payload)
                .correlationId("sale-legacy-1")
                .partitionKey("sale-legacy-1")
                .producedAt(Instant.parse("2026-04-22T00:00:00Z"))
                .build();

        byte[] message = objectMapper.writeValueAsBytes(envelope);
        consumer.onMessage(message, new ConsumerRecord<>("zero.wagering.cmd.v1", 0, 0L, null, message));

        ArgumentCaptor<com.zero.wagering.domain.application.service.PlaceBetCommand> captor =
                ArgumentCaptor.forClass(com.zero.wagering.domain.application.service.PlaceBetCommand.class);
        verify(placeBetApplicationService, times(1)).placeBet(captor.capture());

        com.zero.wagering.domain.application.service.PlaceBetCommand command = captor.getValue();
        assertThat(command.requestId()).isEqualTo("sale-legacy-1");
        assertThat(command.correlationId()).isEqualTo("sale-legacy-1");
    }
}
