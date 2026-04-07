package com.zero.dividend.application;

import com.zero.dividend.domain.application.service.DividendQueryService;
import com.zero.dividend.domain.application.service.DividendReadPort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

    private RaceDividendResponse.DividendDeclarationResponse toResponse(DividendReadPort.DeclaredDividendView view) {
        return new RaceDividendResponse.DividendDeclarationResponse(
                view.poolId(),
                view.raceId(),
                view.poolType(),
                view.declaredAt(),
                view.dividends(),
                view.ruleVersion(),
                view.roundingMode(),
                view.currency()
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
                String currency
        ) {
        }
    }
}
