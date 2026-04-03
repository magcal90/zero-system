package com.zero.settlement.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetSettledData;

/**
 * Port responsible for instructing the wallet service to credit payouts or issue refunds.
 */
public interface WalletSettlementGateway {

    void requestPayout(EventEnvelope<BetSettledData> betSettled);

    void requestRefund(EventEnvelope<BetSettledData> betSettled);

    static WalletSettlementGateway noop() {
        return new WalletSettlementGateway() {
            @Override
            public void requestPayout(EventEnvelope<BetSettledData> betSettled) {
                // no-op
            }

            @Override
            public void requestRefund(EventEnvelope<BetSettledData> betSettled) {
                // no-op
            }
        };
    }
}
