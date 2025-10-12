package com.zero.settlement.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.settlement.SettlementCompletedData;

public interface SettlementEventGateway {

    void publishBetSettled(EventEnvelope<BetSettledData> envelope);

    void publishSettlementCompleted(EventEnvelope<SettlementCompletedData> envelope);
}
