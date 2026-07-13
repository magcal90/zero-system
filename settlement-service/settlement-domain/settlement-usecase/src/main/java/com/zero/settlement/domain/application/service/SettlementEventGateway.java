package com.zero.settlement.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.dividend.CarryForwardDividendDeclaredData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.settlement.BetAdjustmentComputedData;
import com.zero.common.domain.events.settlement.LegSettledData;
import com.zero.common.domain.events.settlement.SettlementCompletedData;

public interface SettlementEventGateway {

    void publishBetSettled(EventEnvelope<BetSettledData> envelope);

    void publishSettlementCompleted(EventEnvelope<SettlementCompletedData> envelope);

    default void publishBetAdjustmentComputed(EventEnvelope<BetAdjustmentComputedData> envelope) {
        // no-op by default for implementations that do not support adjustment publishing yet.
    }

    default void publishDividendDeclared(EventEnvelope<DividendDeclaredData> envelope) {
        // no-op by default for implementations that do not support dividend publishing yet.
    }

    default void publishCarryForwardDividendDeclared(EventEnvelope<CarryForwardDividendDeclaredData> envelope) {
        // no-op by default for implementations that do not support carry-forward publishing yet.
    }

    default void publishLegSettled(EventEnvelope<LegSettledData> envelope) {
        // no-op by default for implementations that do not support leg-settled publishing yet.
    }
}
