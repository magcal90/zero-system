package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.dividend.CarryForwardDividendDeclaredData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.settlement.BetAdjustmentComputedData;
import com.zero.common.domain.events.settlement.LegSettledData;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
import com.zero.infrastructure.outbox.OutboxEventWriter;
import com.zero.settlement.domain.application.service.SettlementEventGateway;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Primary
class OutboxPublishingSettlementEventGateway implements SettlementEventGateway {

    private static final String AGGREGATE_TYPE = "SETTLEMENT";

    private final OutboxEventWriter outboxWriter;

    OutboxPublishingSettlementEventGateway(OutboxEventWriter outboxWriter) {
        this.outboxWriter = outboxWriter;
    }

    @Override
    @Transactional
    public void publishBetSettled(EventEnvelope<BetSettledData> envelope) {
        persist(envelope, envelope.payload().betId(), KafkaTopics.SETTLEMENT_EVENTS);
    }

    @Override
    @Transactional
    public void publishSettlementCompleted(EventEnvelope<SettlementCompletedData> envelope) {
        persist(envelope, envelope.payload().settlementId(), KafkaTopics.SETTLEMENT_EVENTS);
    }

    @Override
    @Transactional
    public void publishBetAdjustmentComputed(EventEnvelope<BetAdjustmentComputedData> envelope) {
        persist(envelope, envelope.payload().betId(), KafkaTopics.SETTLEMENT_EVENTS);
    }

    @Override
    @Transactional
    public void publishLegSettled(EventEnvelope<LegSettledData> envelope) {
        persist(envelope, envelope.payload().betId(), KafkaTopics.SETTLEMENT_EVENTS);
    }

    @Override
    @Transactional
    public void publishDividendDeclared(EventEnvelope<DividendDeclaredData> envelope) {
        persist(envelope, envelope.payload().poolId(), KafkaTopics.DIVIDEND_EVENTS);
    }

    @Override
    @Transactional
    public void publishCarryForwardDividendDeclared(EventEnvelope<CarryForwardDividendDeclaredData> envelope) {
        persist(envelope, envelope.payload().sourceDividendDeclarationId(), KafkaTopics.DIVIDEND_EVENTS);
    }

    private void persist(EventEnvelope<?> envelope, String aggregateId, String topic) {
        String id = aggregateId != null && !aggregateId.isBlank() ? aggregateId : envelope.eventId();
        outboxWriter.persist(AGGREGATE_TYPE, id, topic, envelope);
    }
}
