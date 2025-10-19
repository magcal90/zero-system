package com.zero.infrastructure.outbox;

import com.zero.common.domain.events.EventEnvelope;

/**
 * Serialises event envelopes before storing them in the transactional outbox.
 */
public interface OutboxEventSerializer {

    String serialize(EventEnvelope<?> envelope);
}
