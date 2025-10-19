package com.zero.event.domain.event;

import java.util.UUID;

public interface PoolDomainEvent extends RaceDomainEvent {
    UUID poolId();

    String poolCode();
}
