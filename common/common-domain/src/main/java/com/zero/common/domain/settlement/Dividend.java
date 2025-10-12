package com.zero.common.domain.settlement;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Dividend declaration for a pool as defined in dividend.yaml.
 */
public final class Dividend {

    private final String dividendId;
    private final String poolId;
    private final String raceId;
    private final List<DividendWinningSelection> winningSelections;
    private final Instant declaredAt;

    public Dividend(String dividendId,
                    String poolId,
                    String raceId,
                    List<DividendWinningSelection> winningSelections,
                    Instant declaredAt) {
        this.dividendId = Objects.requireNonNull(dividendId, "dividendId");
        this.poolId = Objects.requireNonNull(poolId, "poolId");
        this.raceId = Objects.requireNonNull(raceId, "raceId");
        this.winningSelections = List.copyOf(Objects.requireNonNull(winningSelections, "winningSelections"));
        this.declaredAt = Objects.requireNonNull(declaredAt, "declaredAt");
    }

    public String dividendId() {
        return dividendId;
    }

    public String poolId() {
        return poolId;
    }

    public String raceId() {
        return raceId;
    }

    public List<DividendWinningSelection> winningSelections() {
        return winningSelections;
    }

    public Instant declaredAt() {
        return declaredAt;
    }
}
