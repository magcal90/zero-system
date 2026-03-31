package com.zero.wagering.messaging;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.wagering.domain.application.service.RollBetContinuationCommand;
import com.zero.wagering.domain.application.service.RollBetReinvestmentService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class RollBetContinuedConsumerTest {

    private RollBetReinvestmentService reinvestmentService;
    private RollBetContinuedConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        reinvestmentService = mock(RollBetReinvestmentService.class);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        consumer = new RollBetContinuedConsumer(new JsonEventEnvelopeReader(objectMapper), reinvestmentService);
    }

    @Test
    void ignoresBootstrapContinuationAtLegOne() throws JacksonException {
        byte[] message = envelope(1, "roll-1", "pool-1");

        consumer.onMessage(message, new ConsumerRecord<>("zero.orchestrator.evt.v1", 0, 0L, null, message));

        verifyNoInteractions(reinvestmentService);
    }

    @Test
    void processesContinuationForSubsequentLeg() throws JacksonException {
        byte[] message = envelope(2, "roll-2", "pool-2");

        consumer.onMessage(message, new ConsumerRecord<>("zero.orchestrator.evt.v1", 0, 0L, null, message));

        ArgumentCaptor<RollBetContinuationCommand> captor = ArgumentCaptor.forClass(RollBetContinuationCommand.class);
        verify(reinvestmentService).continueRollBet(captor.capture());
        RollBetContinuationCommand command = captor.getValue();
        assertThat(command.rollBetId()).isEqualTo("roll-2");
        assertThat(command.toLeg()).isEqualTo(2);
        assertThat(command.totalLegs()).isEqualTo(3);
        assertThat(command.poolId()).isEqualTo("pool-2");
        assertThat(command.accountId()).isEqualTo("acct-2");
        assertThat(command.placeMasks()).contains(1L);
    }

    @Test
    void rejectsContinuationWhenToLegExceedsTotalLegs() throws JacksonException {
        byte[] message = envelope(4, "roll-3", "pool-3");

        assertThatThrownBy(() ->
                consumer.onMessage(message, new ConsumerRecord<>("zero.orchestrator.evt.v1", 0, 0L, null, message)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Unable to process roll-bet continued event");
        verifyNoInteractions(reinvestmentService);
    }

    private byte[] envelope(int toLeg, String rollBetId, String poolId) throws JacksonException {
        Map<String, Object> payload = new HashMap<>();
        payload.put("rollBetId", rollBetId);
        payload.put("fromLeg", toLeg - 1);
        payload.put("toLeg", toLeg);
        payload.put("totalLegs", 3);
        payload.put("poolId", poolId);
        payload.put("accountId", "acct-2");
        payload.put("channel", "WEB");
        payload.put("currency", "HKD");
        payload.put("selectionFormat", "SIMPLE");
        payload.put("placeMasks", List.of(1L, 4L));
        payload.put("lineCount", 1);
        payload.put("stake", "10");
        Map<String, Object> envelope = Map.of(
                "eventId", "event-1",
                "eventType", "roll-bet.continued.v1",
                "eventVersion", "v1",
                "occurredAt", "2026-03-22T00:00:00Z",
                "producedAt", "2026-03-22T00:00:00Z",
                "source", "orchestrator-service",
                "correlationId", rollBetId,
                "partitionKey", rollBetId,
                "payload", payload
        );
        return objectMapper.writeValueAsBytes(envelope);
    }
}
