package com.zero.pool.messaging;

import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;

import java.time.Instant;

/**
 * Simple holder with request metadata for publishing responses.
 */
record PoolRegistrationRequestedContext(PoolRegistrationRequestedData command,
                                        Instant currentTime) {
}
