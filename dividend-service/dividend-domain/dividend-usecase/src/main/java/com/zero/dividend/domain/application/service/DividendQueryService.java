package com.zero.dividend.domain.application.service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DividendQueryService {

    private final DividendReadPort readPort;

    public DividendQueryService(DividendReadPort readPort) {
        this.readPort = readPort;
    }

    public RaceDividendSnapshot getRaceDividendSnapshot(String raceId) {
        List<DividendReadPort.DeclaredDividendView> declarations = readPort.findDeclaredDividendsByRaceId(raceId);
        Map<String, String> dividendsByType = new LinkedHashMap<>();
        for (DividendReadPort.DeclaredDividendView declaration : declarations) {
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

    private String minDividend(Map<Integer, BigDecimal> dividends) {
        if (dividends == null || dividends.isEmpty()) {
            return null;
        }
        BigDecimal min = null;
        for (BigDecimal value : dividends.values()) {
            if (value == null) {
                continue;
            }
            if (min == null || value.compareTo(min) < 0) {
                min = value;
            }
        }
        return min == null ? null : min.toPlainString();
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
            List<DividendReadPort.DeclaredDividendView> declarations
    ) {
    }
}
