package com.zero.pool.domain.application.service;

import com.zero.pool.domain.core.PoolDefinition;
import com.zero.pool.domain.core.PoolSnapshot;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

public class PoolQueryService {

    private final PoolDefinitionRepository definitionRepository;
    private final PoolRepository poolRepository;
    private final PoolOddsProjectionWriter projectionWriter;

    public PoolQueryService(PoolDefinitionRepository definitionRepository,
                            PoolRepository poolRepository,
                            PoolOddsProjectionWriter projectionWriter) {
        this.definitionRepository = definitionRepository;
        this.poolRepository = poolRepository;
        this.projectionWriter = projectionWriter;
    }

    public PoolDetails view(String poolId) {
        PoolDefinition definition = definitionRepository.findByPoolId(poolId)
                .orElseThrow(() -> new IllegalArgumentException("Pool not found: " + poolId));
        PoolOddsView oddsView = projectionWriter.find(poolId)
                .orElseGet(() -> poolRepository.findByPoolId(poolId)
                        .map(ledger -> buildOddsFromSnapshot(ledger.snapshot()))
                        .orElse(null));
        return new PoolDetails(definition, oddsView);
    }

    private PoolOddsView buildOddsFromSnapshot(PoolSnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }
        BigDecimal gross = snapshot.totalStake();
        BigDecimal commissionRate = snapshot.commissionRate();
        BigDecimal net = commissionRate == null
                ? gross
                : gross.subtract(gross.multiply(commissionRate)).setScale(2, RoundingMode.HALF_UP);
        Map<Integer, BigDecimal> dividends = new LinkedHashMap<>();
        snapshot.selectionTotals().forEach((selection, total) -> {
            if (total != null && total.signum() > 0) {
                dividends.put(compatibilitySelectionIndex(selection), net.divide(total, 4, RoundingMode.HALF_UP));
            }
        });
        return new PoolOddsView(snapshot.poolId(), snapshot.raceId(), snapshot.poolType(), gross, net, snapshot.currency(), dividends, snapshot.updatedAt());
    }

    private int compatibilitySelectionIndex(String selectionKey) {
        if (selectionKey == null || selectionKey.isBlank()) {
            return -1;
        }
        int separator = selectionKey.indexOf(':');
        if (separator >= 0 && separator < selectionKey.length() - 1) {
            String suffix = selectionKey.substring(separator + 1);
            if (suffix.chars().allMatch(Character::isDigit)) {
                return Integer.parseInt(suffix);
            }
        }
        try {
            return Integer.parseInt(selectionKey);
        } catch (NumberFormatException ignored) {
            int hashed = selectionKey.hashCode();
            if (hashed == Integer.MIN_VALUE) {
                return 1;
            }
            int positive = Math.abs(hashed);
            return positive == 0 ? 1 : positive;
        }
    }

    public record PoolDetails(PoolDefinition definition, PoolOddsView odds) {
    }
}
