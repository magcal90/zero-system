package com.zero.dividend.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.dividend.domain.application.service.DividendEventGateway;
import com.zero.infrastructure.outbox.OutboxEventWriter;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Primary
class OutboxPublishingDividendEventGateway implements DividendEventGateway {

    private static final String AGGREGATE_TYPE = "POOL";

    private final OutboxEventWriter outboxEventWriter;

    OutboxPublishingDividendEventGateway(OutboxEventWriter outboxEventWriter) {
        this.outboxEventWriter = outboxEventWriter;
    }

    @Override
    @Transactional
    public void publishDividendDeclared(EventEnvelope<DividendDeclaredData> envelope) {
        outboxEventWriter.persist(AGGREGATE_TYPE, envelope.payload().poolId(), KafkaTopics.DIVIDEND_EVENTS, envelope);
    }
}
