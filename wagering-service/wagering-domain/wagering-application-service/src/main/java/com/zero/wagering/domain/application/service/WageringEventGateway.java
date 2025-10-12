package com.zero.wagering.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;

/**
 * Outbound port for publishing wagering-related events.
 */
public interface WageringEventGateway {

    void publishBetPlaced(EventEnvelope<BetPlacedData> envelope);
}
