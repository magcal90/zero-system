package com.zero.common.domain.events.bets;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Command payload requesting the pool service to register an accepted bet.
 */
public record PoolRegistrationRequestedData(String ticketId,
                                            String betId,
                                            String accountId,
                                            String poolId,
                                            String raceId,
                                            BetPoolType product,
                                            List<BetSelection> selections,
                                            BigDecimal unitPrice,
                                            BigDecimal betUnit,
                                            int combinationsCount,
                                            BigDecimal totalStake,
                                            String channel,
                                            String currency,
                                            Instant requestedAt) {

    public PoolRegistrationRequestedData {
        Objects.requireNonNull(ticketId, "ticketId");
        Objects.requireNonNull(betId, "betId");
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(poolId, "poolId");
        Objects.requireNonNull(product, "product");
        selections = List.copyOf(Objects.requireNonNull(selections, "selections"));
        if (selections.isEmpty()) {
            throw new IllegalArgumentException("selections must contain at least one entry");
        }
        unitPrice = requirePositive(unitPrice, "unitPrice");
        betUnit = requirePositive(betUnit, "betUnit");
        if (combinationsCount < 1) {
            throw new IllegalArgumentException("combinationsCount must be >= 1");
        }
        totalStake = requirePositive(totalStake, "totalStake");
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(currency, "currency");
        if (currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code");
        }
        requestedAt = Objects.requireNonNull(requestedAt, "requestedAt");
    }

    private static BigDecimal requirePositive(BigDecimal value, String field) {
        Objects.requireNonNull(value, field);
        if (value.signum() <= 0) {
            throw new IllegalArgumentException(field + " must be greater than zero");
        }
        return value;
    }
}
