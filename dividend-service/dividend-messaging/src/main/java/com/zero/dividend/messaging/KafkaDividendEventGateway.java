package com.zero.dividend.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.dividend.domain.application.service.DividendEventGateway;
import org.springframework.stereotype.Component;

@Component
public class KafkaDividendEventGateway implements DividendEventGateway {

    private final KafkaEventPublisher publisher;

    public KafkaDividendEventGateway(KafkaEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publishDividendDeclared(EventEnvelope<DividendDeclaredData> envelope) {
        publisher.publish(KafkaTopics.DIVIDEND_EVENTS, envelope);
    }
}
