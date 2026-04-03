package com.zero.pool.application.web;

import com.zero.pool.domain.application.service.PoolQueryService;
import com.zero.pool.domain.application.service.PoolQueryService.PoolDetails;
import com.zero.pool.domain.application.service.PoolOddsView;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/pools")
class PoolQueryController {

    private final PoolQueryService queryService;

    PoolQueryController(PoolQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/{poolId}")
    ResponseEntity<PoolDetailsResponse> getPool(@PathVariable String poolId) {
        PoolDetails details = queryService.view(poolId);
        return ResponseEntity.ok(PoolDetailsResponse.from(details));
    }

    @GetMapping("/{poolId}/estimate")
    ResponseEntity<PoolEstimateResponse> getEstimate(@PathVariable String poolId) {
        PoolDetails details = queryService.view(poolId);
        if (details.odds() == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(PoolEstimateResponse.from(details.odds()));
    }

    record PoolDetailsResponse(PoolSummaryResponse summary,
                               PoolEstimateResponse estimate) {
        static PoolDetailsResponse from(PoolDetails details) {
            PoolSummaryResponse summary = PoolSummaryResponse.from(details.definition());
            PoolEstimateResponse estimate = details.odds() == null ? null : PoolEstimateResponse.from(details.odds());
            return new PoolDetailsResponse(summary, estimate);
        }
    }

    record PoolEstimateResponse(String poolId,
                                String raceId,
                                String poolType,
                                String currency,
                                Map<Integer, String> estimatedDividends,
                                String grossAmount,
                                String netAmount) {

        static PoolEstimateResponse from(PoolOddsView view) {
            Map<Integer, String> odds = view.estimatedDividends().entrySet().stream()
                    .collect(java.util.stream.Collectors.toMap(
                            Map.Entry::getKey,
                            entry -> entry.getValue().setScale(4, java.math.RoundingMode.HALF_UP).toPlainString(),
                            (left, right) -> left,
                            java.util.LinkedHashMap::new
                    ));
            return new PoolEstimateResponse(
                    view.poolId(),
                    view.raceId(),
                    view.poolType(),
                    view.currency(),
                    odds,
                    view.grossAmount().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(),
                    view.netAmount().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()
            );
        }
    }
}
