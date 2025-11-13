package com.zero.common.domain.events.settlement;

/**
 * Outcome states for an individual leg within a roll bet workflow.
 */
public enum LegSettlementOutcome {
    WIN,
    LOSS,
    REFUND,
    VOID
}
