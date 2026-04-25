package com.zero.onlinesale.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.OnlineSaleBetPlacementRequestedData;
import com.zero.infrastructure.outbox.OutboxEventWriter;
import com.zero.onlinesale.application.port.output.OnlineSaleEventPublisher;
import com.zero.onlinesale.domain.model.OnlineSaleReceipt;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
@Primary
public class OutboxPublishingOnlineSaleEventPublisher implements OnlineSaleEventPublisher {

    private static final String AGGREGATE_TYPE = "online-sale";
    private static final String SOURCE_SERVICE = "online-sale-service";

    private final OutboxEventWriter outboxEventWriter;

    public OutboxPublishingOnlineSaleEventPublisher(OutboxEventWriter outboxEventWriter) {
        this.outboxEventWriter = outboxEventWriter;
    }

    @Override
    @Transactional
    public void publishSubmitted(OnlineSaleReceipt receipt) {
        outboxEventWriter.persist(
                AGGREGATE_TYPE,
                receipt.saleId().toString(),
                KafkaTopics.WAGERING_COMMANDS,
                envelope(receipt)
        );
    }

    private EventEnvelope<OnlineSaleBetPlacementRequestedData> envelope(OnlineSaleReceipt receipt) {
        OnlineSaleBetPlacementRequestedData payload = new OnlineSaleBetPlacementRequestedData(
                receipt.saleId().toString(),
                receipt.requestId(),
                receipt.customerId(),
                receipt.meetingId(),
                receipt.raceNo(),
                receipt.betType(),
                receipt.amount(),
                receipt.currency(),
                receipt.selections(),
                receipt.status(),
                receipt.acceptedAt()
        );

        return EventEnvelope.<OnlineSaleBetPlacementRequestedData>builder(
                        receipt.saleId().toString(),
                        "online-sale.bet-placement-requested.v1",
                        "v1",
                        receipt.acceptedAt(),
                        SOURCE_SERVICE,
                        payload)
                .correlationId(receipt.requestId())
                .partitionKey(receipt.requestId())
                .producedAt(Instant.now())
                .build();
    }
}
