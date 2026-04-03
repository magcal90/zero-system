package com.zero.wagering.application.reconciliation;

import com.zero.wagering.domain.application.service.StalePoolRequestedSagaReconciliationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Delivery-side scheduler adapter for stale POOL_REQUESTED reconciliation.
 */
@Component
public class StalePoolRequestedSagaReconciler {

    private final StalePoolRequestedSagaReconciliationService reconciliationService;
    private final boolean enabled;
    private final boolean dryRun;
    private final Duration staleAfter;
    private final int batchSize;

    public StalePoolRequestedSagaReconciler(StalePoolRequestedSagaReconciliationService reconciliationService,
                                            @Value("${wagering.reconciliation.stale-pool-requested.enabled:false}") boolean enabled,
                                            @Value("${wagering.reconciliation.stale-pool-requested.dry-run:true}") boolean dryRun,
                                            @Value("${wagering.reconciliation.stale-pool-requested.stale-after:PT15M}") Duration staleAfter,
                                            @Value("${wagering.reconciliation.stale-pool-requested.batch-size:20}") int batchSize) {
        this.reconciliationService = reconciliationService;
        this.enabled = enabled;
        this.dryRun = dryRun;
        this.staleAfter = staleAfter;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString = "${wagering.reconciliation.stale-pool-requested.interval:PT1M}")
    public void reconcile() {
        reconciliationService.reconcile(enabled, dryRun, staleAfter, batchSize);
    }
}
