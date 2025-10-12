package com.zero.common.domain.events.wallet;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Event payload requesting a wallet debit operation.
 */
public record WalletDebitRequestedData(String walletId,
                                       String accountId,
                                       BigDecimal amount,
                                       String currency,
                                       String referenceId,
                                       Instant requestedAt) {
}
