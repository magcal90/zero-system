package com.zero.wagering.application.reconciliation;

import com.zero.wagering.domain.application.service.BetPlacementSaga;
import com.zero.wagering.domain.application.service.BetPlacementSagaRepository;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.TicketStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Periodically marks stale POOL_REQUESTED sagas with deterministic reconciliation actions.
 * The first increment is intentionally replay-first and non-destructive.
 */
@Component
public class StalePoolRequestedSagaReconciler {

    private static final Logger LOGGER = LoggerFactory.getLogger(StalePoolRequestedSagaReconciler.class);

    static final String ACTION_REPLAY_FIRST = "REPLAY_FIRST";
    static final String ACTION_REFUND_ELIGIBLE = "REFUND_ELIGIBLE";

    private final BetPlacementSagaRepository sagaRepository;
    private final TicketRepository ticketRepository;
    private final PlaceBetApplicationService placeBetApplicationService;
    private final Clock clock;
    private final boolean enabled;
    private final boolean dryRun;
    private final Duration staleAfter;
    private final int batchSize;

    public StalePoolRequestedSagaReconciler(BetPlacementSagaRepository sagaRepository,
                                            TicketRepository ticketRepository,
                                            PlaceBetApplicationService placeBetApplicationService,
                                            Clock clock,
                                            @Value("${wagering.reconciliation.stale-pool-requested.enabled:false}") boolean enabled,
                                            @Value("${wagering.reconciliation.stale-pool-requested.dry-run:true}") boolean dryRun,
                                            @Value("${wagering.reconciliation.stale-pool-requested.stale-after:PT15M}") Duration staleAfter,
                                            @Value("${wagering.reconciliation.stale-pool-requested.batch-size:20}") int batchSize) {
        this.sagaRepository = sagaRepository;
        this.ticketRepository = ticketRepository;
        this.placeBetApplicationService = placeBetApplicationService;
        this.clock = clock;
        this.enabled = enabled;
        this.dryRun = dryRun;
        this.staleAfter = staleAfter;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString = "${wagering.reconciliation.stale-pool-requested.interval:PT1M}")
    public void reconcile() {
        if (!enabled || staleAfter.isNegative() || staleAfter.isZero() || batchSize <= 0) {
            return;
        }
        Instant now = clock.instant();
        Instant cutoff = now.minus(staleAfter);
        List<BetPlacementSaga> staleSagas = sagaRepository.findStalePoolRequested(cutoff, batchSize);
        if (staleSagas.isEmpty()) {
            return;
        }
        staleSagas.forEach(saga -> markAction(saga, now));
    }

    private void markAction(BetPlacementSaga saga, Instant now) {
        String action = resolveAction(saga);
        BetPlacementSaga marked = saga.markStaleReview(action, now);
        sagaRepository.save(marked);
        if (dryRun) {
            LOGGER.warn("Stale POOL_REQUESTED saga review marked requestId={} ticketId={} action={} dryRun=true",
                    saga.requestId(), saga.ticketId(), action);
            return;
        }
        if (ACTION_REFUND_ELIGIBLE.equals(action)) {
            boolean requested = placeBetApplicationService.requestTimeoutRefund(marked, now, "POOL_REQUEST_TIMEOUT");
            LOGGER.info("Stale POOL_REQUESTED saga compensation requestId={} ticketId={} action={} requested={}",
                    saga.requestId(), saga.ticketId(), action, requested);
            return;
        }
        LOGGER.info("Stale POOL_REQUESTED saga review marked requestId={} ticketId={} action={}",
                saga.requestId(), saga.ticketId(), action);
    }

    private String resolveAction(BetPlacementSaga saga) {
        TicketStatus status = ticketRepository.findByTicketId(saga.ticketId())
                .map(ticket -> ticket.status())
                .orElse(TicketStatus.PENDING);
        if (status == TicketStatus.REJECTED) {
            return ACTION_REFUND_ELIGIBLE;
        }
        return ACTION_REPLAY_FIRST;
    }
}
