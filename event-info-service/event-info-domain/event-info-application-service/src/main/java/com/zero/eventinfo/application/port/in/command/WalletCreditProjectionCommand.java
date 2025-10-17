package com.zero.eventinfo.application.port.in.command;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record WalletCreditProjectionCommand(UUID raceId,
                                            long creditCents,
                                            Instant occurredAt) {
    public WalletCreditProjectionCommand {
        raceId = Objects.requireNonNull(raceId, "raceId must not be null");
        if (creditCents < 0) {
            throw new IllegalArgumentException("creditCents must be non-negative");
        }
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }
}
