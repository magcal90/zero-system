package com.zero.wagering.messaging;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.messaging.command.PlaceBetCommandMessage;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class PlaceBetCommandConsumerTest {

    private PlaceBetApplicationService placeBetApplicationService;
    private PlaceBetCommandConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        placeBetApplicationService = mock(PlaceBetApplicationService.class);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        consumer = new PlaceBetCommandConsumer(objectMapper, new JsonEventEnvelopeReader(objectMapper), placeBetApplicationService);
    }

    @Test
    void consumesPlaceBetCommand() throws JacksonException {
        PlaceBetCommandMessage.BetSelectionMessage selection = new PlaceBetCommandMessage.BetSelectionMessage(
                com.zero.common.domain.bets.BetPoolType.WIN,
                com.zero.common.domain.bets.SelectionFormat.SIMPLE,
                List.of(1L),
                1,
                Map.of()
        );
        PlaceBetCommandMessage payload = new PlaceBetCommandMessage(
                "ticket-1",
                "request-1",
                "corr-1",
                "acct-1",
                "ONLINE",
                "HKD",
                List.of(new PlaceBetCommandMessage.BetEntryMessage(
                        "bet-1",
                        "pool-1",
                        BigDecimal.ONE,
                        BigDecimal.TEN,
                        1,
                        BigDecimal.TEN,
                        selection
                ))
        );
        byte[] message = PlaceBetCommandConsumer.buildJsonEnvelope("event-1", payload, objectMapper);

        consumer.onMessage(message, new ConsumerRecord<>("zero.wagering.cmd.v1", 0, 0L, null, message));

        ArgumentCaptor<com.zero.wagering.domain.application.service.PlaceBetCommand> captor =
                ArgumentCaptor.forClass(com.zero.wagering.domain.application.service.PlaceBetCommand.class);
        verify(placeBetApplicationService).placeBet(captor.capture());
        assertThat(captor.getValue().accountId()).isEqualTo("acct-1");
        assertThat(captor.getValue().bets()).hasSize(1);
    }
}
