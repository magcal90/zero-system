package com.zero.wagering.domain.application.service;

/**
 * Lifecycle markers for the bet placement saga.
 */
public enum BetPlacementSagaStatus {
    PENDING_DEBIT,
    DEBIT_REQUESTED,
    DEBIT_CONFIRMED,
    REFUND_REQUESTED,
    DEBIT_FAILED,
    COMPLETED
}
