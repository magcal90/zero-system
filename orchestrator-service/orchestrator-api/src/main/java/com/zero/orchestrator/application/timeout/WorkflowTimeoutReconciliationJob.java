package com.zero.orchestrator.application.timeout;

import com.zero.orchestrator.application.service.WorkflowService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
@ConditionalOnProperty(
        prefix = "orchestrator.timeout-reconciliation",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class WorkflowTimeoutReconciliationJob {

    private static final Logger log = LoggerFactory.getLogger(WorkflowTimeoutReconciliationJob.class);

    private final WorkflowService workflowService;
    private final long staleAfterMs;
    private final int maxWorkflows;

    public WorkflowTimeoutReconciliationJob(WorkflowService workflowService,
                                            org.springframework.core.env.Environment environment) {
        this.workflowService = workflowService;
        this.staleAfterMs = environment.getProperty(
                "orchestrator.timeout-reconciliation.stale-after-ms",
                Long.class,
                300000L
        );
        this.maxWorkflows = environment.getProperty(
                "orchestrator.timeout-reconciliation.max-workflows",
                Integer.class,
                100
        );
    }

    @Scheduled(fixedDelayString = "${orchestrator.timeout-reconciliation.fixed-delay-ms:60000}")
    public void reconcileStaleWorkflows() {
        Duration staleAfter = Duration.ofMillis(Math.max(1L, staleAfterMs));
        int limit = Math.max(1, maxWorkflows);
        int reconciled = workflowService.reconcileTimedOutWorkflows(staleAfter, limit, Instant.now());
        if (reconciled > 0) {
            log.warn("Workflow timeout reconciliation marked {} workflows as failed (staleAfterMs={}, maxWorkflows={})",
                    reconciled, staleAfterMs, maxWorkflows);
        } else {
            log.debug("Workflow timeout reconciliation completed with no stale workflows");
        }
    }
}

