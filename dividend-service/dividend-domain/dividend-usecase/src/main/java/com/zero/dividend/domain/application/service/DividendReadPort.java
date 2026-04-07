package com.zero.dividend.domain.application.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public interface DividendReadPort {

    List<DeclaredDividendView> findDeclaredDividendsByRaceId(String raceId);

    record DeclaredDividendView(
            String poolId,
            String raceId,
            String poolType,
            Instant declaredAt,
            Map<Integer, java.math.BigDecimal> dividends,
            String ruleVersion,
            String roundingMode,
            String currency
    ) {
    }
}
