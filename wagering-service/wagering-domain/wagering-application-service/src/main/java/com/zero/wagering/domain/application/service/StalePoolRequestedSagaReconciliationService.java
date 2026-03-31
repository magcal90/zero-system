package com.zero.wagering.domain.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Use-case orchestration for stale POOL_REQUESTED saga reconciliation.
 */
public class StalePoolRequestedSagaReconciliationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(StalePoolRequestedSagaReconciliationService.class);

    static final String ACTION_REPLAY_FIRST = "REPLAY_FIRST";
    static final String ACTION_REFUND_ELIGIBLE = "REFUND_ELIGIBLE";

    private final BetPlacementSagaRepository sagaRepository;
    private final TicketRepository ticketRepository;
    private final PlaceBetApplicationService placeBetApplicationService;
    private final Clock clock;

    public StalePoolRequestedSagaReconciliationService(BetPlacementSagaRepository sagaRepository,
                                                       TicketRepository ticketRepository,
                                                       PlaceBetApplicationService placeBetApplicationService,
                                                       Clock clock) {
        this.sagaRepository = sagaRepository;
        this.ticketRepository = ticketRepository;
        this.placeBetApplicationService = placeBetApplicationService;
        this.clock = clock;
    }

    public void reconcile(boolean enabled, boolean dryRun, Duration staleAfter, int batchSize) {
        if (!enabled || staleAfter.isNegative() || staleAfter.isZero() || batchSize <= 0) {
            return;
        }
        Instant now = clock.instant();
        Instant cutoff = now.minus(staleAfter);
        List<BetPlacementSaga> staleSagas = sagaRepository.findStalePoolRequested(cutoff, batchSize);
        if (staleSagas.isEmpty()) {
            return;
        }
        staleSagas.forEach(saga -> markAction(saga, dryRun, now));
    }

    private void markAction(BetPlacementSaga saga, boolean dryRun, Instant now) {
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
