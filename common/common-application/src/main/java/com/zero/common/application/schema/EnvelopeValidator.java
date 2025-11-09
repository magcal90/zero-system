package com.zero.common.application.schema;

import com.zero.common.domain.events.EventEnvelope;

import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Validates core envelope metadata fields.
 */
public class EnvelopeValidator {

    private static final Pattern EVENT_TYPE_PATTERN =
            Pattern.compile("^[a-z]+\\.[a-z]+\\.[a-z0-9\\-]+\\.v[0-9]+$");
    private static final Pattern VERSION_PATTERN = Pattern.compile("^v[0-9]+$");

    public void validate(EventEnvelope<?> envelope) {
        Objects.requireNonNull(envelope, "envelope");

        requireNonBlank(envelope.eventId(), "eventId");
        requireNonBlank(envelope.eventType(), "eventType");
        requireNonBlank(envelope.eventVersion(), "eventVersion");
        requireNonBlank(envelope.source(), "source");
        requireNonBlank(envelope.correlationId(), "correlationId");

        if (!EVENT_TYPE_PATTERN.matcher(envelope.eventType()).matches()) {
            throw new ContractViolationException("eventType must match {context}.{entity}.{event}.v# pattern");
        }
        if (!VERSION_PATTERN.matcher(envelope.eventVersion()).matches()) {
            throw new ContractViolationException("eventVersion must use 'v#' semantic");
        }

        requireInstant(envelope.occurredAt(), "occurredAt");
        requireInstant(envelope.producedAt(), "producedAt");

        if (envelope.payload() == null) {
            throw new ContractViolationException("payload must not be null");
        }
        envelope.partitionKey().ifPresent(key -> {
            if (key.isBlank()) {
                throw new ContractViolationException("partitionKey must not be blank when provided");
            }
        });
        envelope.schemaRef().ifPresent(ref -> {
            if (ref.isBlank()) {
                throw new ContractViolationException("schemaRef must not be blank when provided");
            }
        });
    }

    private void requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ContractViolationException(field + " must not be blank");
        }
    }

    private void requireInstant(Instant instant, String field) {
        if (instant == null) {
            throw new ContractViolationException(field + " must be provided");
        }
    }
}
