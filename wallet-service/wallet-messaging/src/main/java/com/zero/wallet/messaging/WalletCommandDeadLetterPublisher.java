package com.zero.wallet.messaging;

import com.zero.common.domain.events.EventEnvelope;

public interface WalletCommandDeadLetterPublisher {

    void publish(EventEnvelope<?> envelope,
                 String errorReason,
                 String idempotencyKey,
                 Throwable cause);
}
