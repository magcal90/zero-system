package com.zero.common.application.messaging;

import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;

/**
 * Base template for Kafka consumers ensuring envelopes and payloads are validated.
 */
public abstract class KafkaEventConsumer<T> {

    private final EnvelopeValidator envelopeValidator;
    private final PayloadValidator payloadValidator;

    protected KafkaEventConsumer(EnvelopeValidator envelopeValidator, PayloadValidator payloadValidator) {
        this.envelopeValidator = envelopeValidator;
        this.payloadValidator = payloadValidator;
    }

    public void consume(EventEnvelope<T> envelope, String schemaRef) {
        envelopeValidator.validate(envelope);
        payloadValidator.validate(schemaRef, envelope.payload());
        handle(envelope);
    }

    protected abstract void handle(EventEnvelope<T> envelope);
}
