package com.zero.wagering.domain.core;

/**
 * Primary domain port for evaluating a ticket and producing accepted bet aggregates.
 */
public interface BetPlacementService {

    BetPlacementResult placeTicket(BetPlacementRequest request);
}
