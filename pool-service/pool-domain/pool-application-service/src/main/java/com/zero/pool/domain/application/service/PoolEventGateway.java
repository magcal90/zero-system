package com.zero.pool.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolUpdatedData;

public interface PoolEventGateway {

    void publishPoolUpdated(EventEnvelope<PoolUpdatedData> envelope);
}
