package com.zero.wagering.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;

/**
 * Outbound port for publishing wagering-related events.
 */
public interface WageringEventGateway {

    void publishBetRequested(EventEnvelope<BetPlacementRequestedData> envelope);

    void publishBetPlaced(EventEnvelope<BetPlacedData> envelope);

    void publishWalletDebitRequested(EventEnvelope<WalletDebitRequestedData> envelope);

    void publishWalletRefundRequested(EventEnvelope<WalletRefundRequestedData> envelope);
}
