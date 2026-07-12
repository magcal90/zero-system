package com.zero.settlement.domain.application.service;

import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.settlement.domain.application.service.model.DividendRecord;
import com.zero.settlement.domain.core.resulting.DividendDeclarationLine;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DividendQueryService {

    private final DividendRepository dividendRepository;
    private final ResultingInputRepository resultingInputRepository;

    public DividendQueryService(DividendRepository dividendRepository,
                                ResultingInputRepository resultingInputRepository) {
        this.dividendRepository = dividendRepository;
        this.resultingInputRepository = resultingInputRepository;
    }

    public RaceDividendSnapshot getRaceDividendSnapshot(String raceId) {
        Map<String, String> poolTypes = resultingInputRepository.findSnapshotsByRaceId(raceId).stream()
                .collect(java.util.stream.Collectors.toMap(
                        PoolSnapshotData::poolId,
                        PoolSnapshotData::poolType,
                        (left, right) -> left
                ));
        List<DeclaredDividendView> declarations = dividendRepository.findByRaceId(raceId).stream()
                .map(record -> toView(record, poolTypes.get(record.poolId())))
                .toList();
        Map<String, String> dividendsByType = new LinkedHashMap<>();
        for (DeclaredDividendView declaration : declarations) {
            String normalizedPoolType = normalizePoolType(declaration.poolType());
            if (normalizedPoolType == null || dividendsByType.containsKey(normalizedPoolType)) {
                continue;
            }
            String minimum = minDividend(declaration.dividends());
            if (minimum != null) {
                dividendsByType.put(normalizedPoolType, minimum);
            }
        }
        return new RaceDividendSnapshot(raceId, dividendsByType, declarations);
    }

    private DeclaredDividendView toView(DividendRecord record, String poolType) {
        return new DeclaredDividendView(
                record.poolId(),
                record.raceId(),
                poolType,
                record.declaredAt(),
                record.dividends(),
                record.ruleVersion(),
                record.roundingMode(),
                record.currency(),
                record.carryForwardAmount(),
                record.resultRows(),
                record.poolOutcome()
        );
    }

    private String minDividend(Map<Integer, BigDecimal> dividends) {
        if (dividends == null || dividends.isEmpty()) {
            return null;
        }
        return dividends.values().stream()
                .filter(java.util.Objects::nonNull)
                .min(BigDecimal::compareTo)
                .map(BigDecimal::toPlainString)
                .orElse(null);
    }

    private String normalizePoolType(String input) {
        if (input == null) {
            return null;
        }
        String upper = input.trim().toUpperCase(Locale.ROOT);
        return switch (upper) {
            case "WIN" -> "WIN";
            case "PLA", "PLACE" -> "PLA";
            case "FCT", "FORECAST" -> "FCT";
            case "PFT", "PLACE_FORECAST" -> "PFT";
            default -> null;
        };
    }

    public record RaceDividendSnapshot(
            String raceId,
            Map<String, String> dividendsByType,
            List<DeclaredDividendView> declarations
    ) {
    }

    public record DeclaredDividendView(
            String poolId,
            String raceId,
            String poolType,
            Instant declaredAt,
            Map<Integer, BigDecimal> dividends,
            String ruleVersion,
            String roundingMode,
            String currency,
            BigDecimal carryForwardAmount,
            List<DividendDeclarationLine> resultRows,
            String poolOutcome
    ) {
    }
}
