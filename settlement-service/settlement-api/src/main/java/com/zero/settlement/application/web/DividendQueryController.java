package com.zero.settlement.application.web;

import com.zero.settlement.domain.application.service.DividendQueryService;
import com.zero.settlement.domain.core.resulting.DividendDeclarationLine;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/dividends")
public class DividendQueryController {

    private final DividendQueryService dividendQueryService;

    public DividendQueryController(DividendQueryService dividendQueryService) {
        this.dividendQueryService = dividendQueryService;
    }

    @GetMapping("/races/{raceId}")
    public RaceDividendResponse getRaceDividends(@PathVariable String raceId) {
        DividendQueryService.RaceDividendSnapshot snapshot = dividendQueryService.getRaceDividendSnapshot(raceId);
        List<RaceDividendResponse.DividendDeclarationResponse> declarations = snapshot.declarations().stream()
                .map(this::toResponse)
                .toList();
        return new RaceDividendResponse(snapshot.raceId(), snapshot.dividendsByType(), declarations);
    }

    private RaceDividendResponse.DividendDeclarationResponse toResponse(DividendQueryService.DeclaredDividendView view) {
        return new RaceDividendResponse.DividendDeclarationResponse(
                view.poolId(),
                view.raceId(),
                view.poolType(),
                view.declaredAt(),
                view.dividends(),
                view.ruleVersion(),
                view.roundingMode(),
                view.currency(),
                view.carryForwardAmount(),
                view.resultRows().stream()
                        .map(this::toResponse)
                        .toList(),
                view.poolOutcome()
        );
    }

    private RaceDividendResponse.DividendResultRowResponse toResponse(DividendDeclarationLine row) {
        return new RaceDividendResponse.DividendResultRowResponse(
                row.selectionKey(),
                row.theoreticalAllocationWeight(),
                row.finalPayoutAllocationWeight(),
                row.winningUnits(),
                row.rawDividend(),
                row.declaredDividend(),
                row.dividendPayable(),
                row.fraction(),
                row.subsidyTopUp(),
                row.status()
        );
    }

    public record RaceDividendResponse(
            String raceId,
            Map<String, String> dividendsByType,
            List<DividendDeclarationResponse> declarations
    ) {
        public record DividendDeclarationResponse(
                String poolId,
                String raceId,
                String poolType,
                java.time.Instant declaredAt,
                Map<Integer, java.math.BigDecimal> dividends,
                String ruleVersion,
                String roundingMode,
                String currency,
                BigDecimal carryForwardAmount,
                List<DividendResultRowResponse> resultRows,
                String poolOutcome
        ) {
        }

        public record DividendResultRowResponse(
                String selectionKey,
                BigDecimal theoreticalAllocationWeight,
                BigDecimal finalPayoutAllocationWeight,
                BigDecimal winningUnits,
                BigDecimal rawDividend,
                BigDecimal declaredDividend,
                BigDecimal dividendPayable,
                BigDecimal fraction,
                BigDecimal subsidyTopUp,
                String status
        ) {
        }
    }
}
