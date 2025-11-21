package com.zero.pool.application.web;

import com.zero.pool.domain.application.service.PoolReconciliationService;
import com.zero.pool.domain.application.service.PoolReconciliationService.PoolReconciliationRecord;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/pools/reconciliation")
class PoolReconciliationController {

    private final PoolReconciliationService reconciliationService;

    PoolReconciliationController(PoolReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @GetMapping("/races/{raceId}")
    ResponseEntity<List<PoolReconciliationResponse>> reconcileRace(@PathVariable String raceId) {
        List<PoolReconciliationRecord> records = reconciliationService.reconcileRace(raceId);
        if (records.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        List<PoolReconciliationResponse> response = records.stream()
                .map(PoolReconciliationResponse::from)
                .toList();
        return ResponseEntity.ok(response);
    }

    record PoolReconciliationResponse(String poolId,
                                      String raceId,
                                      String poolType,
                                      String currency,
                                      Map<Integer, String> estimatedDividends,
                                      String grossAmount,
                                      String netAmount,
                                      Instant updatedAt,
                                      boolean stale) {

        static PoolReconciliationResponse from(PoolReconciliationRecord record) {
            var view = record.oddsView();
            Map<Integer, String> dividends = view.estimatedDividends().entrySet().stream()
                    .collect(java.util.stream.Collectors.toMap(
                            Map.Entry::getKey,
                            entry -> entry.getValue().setScale(4, java.math.RoundingMode.HALF_UP).toPlainString(),
                            (left, right) -> left,
                            java.util.LinkedHashMap::new
                    ));
            return new PoolReconciliationResponse(
                    view.poolId(),
                    view.raceId(),
                    view.poolType(),
                    view.currency(),
                    dividends,
                    view.grossAmount().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(),
                    view.netAmount().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(),
                    view.updatedAt(),
                    record.stale()
            );
        }
    }
}
