package com.zero.pool.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.pool.PoolUpdatedData;

public interface PoolEventGateway {

    void publishPoolUpdated(EventEnvelope<PoolUpdatedData> envelope);

    void publishPoolSnapshot(EventEnvelope<PoolSnapshotData> envelope);

    void publishBetRegistered(EventEnvelope<BetRegisteredData> envelope);

    void publishBetRejected(EventEnvelope<BetRejectedData> envelope);
}
