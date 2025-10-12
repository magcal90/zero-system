package com.zero.common.application.schema;

import com.zero.common.domain.events.EventEnvelope;

/**
 * Validates core envelope metadata fields.
 */
public class EnvelopeValidator {

    public void validate(EventEnvelope<?> envelope) {
        if (envelope.eventId().isBlank()) {
            throw new ContractViolationException("eventId must not be blank");
        }
        if (envelope.eventType().isBlank()) {
            throw new ContractViolationException("eventType must not be blank");
        }
    }
}
