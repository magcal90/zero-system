package com.zero.wagering.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import com.zero.common.domain.events.ticket.TicketUpdatedData;

import java.util.Map;

/**
 * Outbound port for publishing wagering-related events.
 */
public interface WageringEventGateway {

    void publishBetRequested(EventEnvelope<BetPlacementRequestedData> envelope);

    void publishBetPlaced(EventEnvelope<BetPlacedData> envelope);

    void publishRollBetPlaced(EventEnvelope<Map<String, Object>> envelope);

    void publishPoolRegistrationRequested(EventEnvelope<PoolRegistrationRequestedData> envelope);

    void publishWalletDebitRequested(EventEnvelope<WalletDebitRequestedData> envelope);

    void publishWalletRefundRequested(EventEnvelope<WalletRefundRequestedData> envelope);

    void publishTicketIssued(EventEnvelope<TicketIssuedData> envelope);

    void publishTicketUpdated(EventEnvelope<TicketUpdatedData> envelope);
}
