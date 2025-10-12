package com.zero.common.application.messaging;

import java.time.Instant;

/**
 * Metadata extracted from the shared event envelope.
 */
public record EnvelopeMetadata(String eventId,
                               String eventType,
                               String eventVersion,
                               Instant timestamp,
                               String correlationId,
                               String source) {
}
