package com.zero.wagering.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KafkaWageringEventGatewayTest {

    private final RecordingPublisher publisher = new RecordingPublisher();
    private final KafkaWageringEventGateway gateway = new KafkaWageringEventGateway(publisher);

    @Test
    void forwardsBetPlacedEnvelopeToKafkaTopic() {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                null,
                Map.of()
        );

        BetPlacedData payload = new BetPlacedData(
                "ticket-1",
                "bet-1",
                "acct-1",
                "pool-1",
                selection,
                BigDecimal.ONE,
                "HKD",
                "RETAIL_TERMINAL",
                "ACCEPTED",
                Instant.now()
        );

        EventEnvelope<BetPlacedData> envelope = new EventEnvelope<>(
                "event-1",
                "betting.bet.placed.v1",
                "v1",
                Instant.now(),
                "corr-1",
                "wagering-service",
                payload
        );

        gateway.publishBetPlaced(envelope);

        assertEquals(KafkaTopics.BET_EVENTS, publisher.topic);
        assertEquals(envelope, publisher.envelope);
    }

    private static final class RecordingPublisher extends KafkaEventPublisher {

        private String topic;
        private EventEnvelope<?> envelope;

        private RecordingPublisher() {
            super(null, null);
        }

        @Override
        public <T> void publish(String topic, EventEnvelope<T> envelope) {
            this.topic = topic;
            this.envelope = envelope;
        }
    }
}
