package com.zero.common.domain.settlement;

/**
 * Winning selection entry within a dividend declaration.
 */
public record DividendWinningSelection(String selection,
                                       double dividendPerUnit,
                                       String mask) {
}
