package com.zero.wagering.application.reconciliation;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.wagering.domain.application.service.BetPlacementSaga;
import com.zero.wagering.domain.application.service.BetPlacementSagaRepository;
import com.zero.wagering.domain.application.service.BetPlacementSagaStatus;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.domain.application.service.StalePoolRequestedSagaReconciliationService;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.TicketStatus;
import com.zero.wagering.domain.application.service.WageringTicket;
import com.zero.wagering.domain.core.BetDescriptor;
import com.zero.wagering.domain.core.BetSelectionDescriptor;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StalePoolRequestedSagaReconcilerTest {

    @Test
    void marksReplayFirstWhenTicketNotRejected() {
        Instant now = Instant.parse("2026-03-24T00:00:00Z");
        InMemorySagaRepository sagaRepository = new InMemorySagaRepository(staleSaga(now.minusSeconds(3600)));
        InMemoryTicketRepository ticketRepository = new InMemoryTicketRepository(Optional.empty());
        RecordingPlaceBetApplicationService placeBetApplicationService = new RecordingPlaceBetApplicationService();
        StalePoolRequestedSagaReconciliationService reconciliationService = new StalePoolRequestedSagaReconciliationService(
                sagaRepository,
                ticketRepository,
                placeBetApplicationService,
                Clock.fixed(now, ZoneOffset.UTC)
        );
        StalePoolRequestedSagaReconciler reconciler = new StalePoolRequestedSagaReconciler(
                reconciliationService,
                true,
                true,
                java.time.Duration.ofMinutes(15),
                10
        );

        reconciler.reconcile();

        assertEquals(1, sagaRepository.saved.size());
        assertEquals("STALE_POOL_REQUESTED:REPLAY_FIRST", sagaRepository.saved.get(0).failureReason());
    }

    @Test
    void marksRefundEligibleWhenTicketRejected() {
        Instant now = Instant.parse("2026-03-24T00:00:00Z");
        InMemorySagaRepository sagaRepository = new InMemorySagaRepository(staleSaga(now.minusSeconds(3600)));
        WageringTicket rejectedTicket = new WageringTicket(
                "ticket-1",
                "req-1",
                "corr-1",
                "acct-1",
                "ONLINE",
                "HKD",
                now.minusSeconds(7200),
                TicketStatus.REJECTED,
                0,
                1,
                List.of()
        );
        InMemoryTicketRepository ticketRepository = new InMemoryTicketRepository(Optional.of(rejectedTicket));
        RecordingPlaceBetApplicationService placeBetApplicationService = new RecordingPlaceBetApplicationService();
        StalePoolRequestedSagaReconciliationService reconciliationService = new StalePoolRequestedSagaReconciliationService(
                sagaRepository,
                ticketRepository,
                placeBetApplicationService,
                Clock.fixed(now, ZoneOffset.UTC)
        );
        StalePoolRequestedSagaReconciler reconciler = new StalePoolRequestedSagaReconciler(
                reconciliationService,
                true,
                true,
                java.time.Duration.ofMinutes(15),
                10
        );

        reconciler.reconcile();

        assertEquals(1, sagaRepository.saved.size());
        assertEquals("STALE_POOL_REQUESTED:REFUND_ELIGIBLE", sagaRepository.saved.get(0).failureReason());
    }

    @Test
    void skipsWhenDisabled() {
        Instant now = Instant.parse("2026-03-24T00:00:00Z");
        InMemorySagaRepository sagaRepository = new InMemorySagaRepository(staleSaga(now.minusSeconds(3600)));
        InMemoryTicketRepository ticketRepository = new InMemoryTicketRepository(Optional.empty());
        RecordingPlaceBetApplicationService placeBetApplicationService = new RecordingPlaceBetApplicationService();
        StalePoolRequestedSagaReconciliationService reconciliationService = new StalePoolRequestedSagaReconciliationService(
                sagaRepository,
                ticketRepository,
                placeBetApplicationService,
                Clock.fixed(now, ZoneOffset.UTC)
        );
        StalePoolRequestedSagaReconciler reconciler = new StalePoolRequestedSagaReconciler(
                reconciliationService,
                false,
                true,
                java.time.Duration.ofMinutes(15),
                10
        );

        reconciler.reconcile();

        assertTrue(sagaRepository.saved.isEmpty());
    }

    @Test
    void nonDryRunRefundEligibleTriggersTimeoutRefundRequest() {
        Instant now = Instant.parse("2026-03-24T00:00:00Z");
        InMemorySagaRepository sagaRepository = new InMemorySagaRepository(staleSaga(now.minusSeconds(3600)));
        WageringTicket rejectedTicket = new WageringTicket(
                "ticket-1",
                "req-1",
                "corr-1",
                "acct-1",
                "ONLINE",
                "HKD",
                now.minusSeconds(7200),
                TicketStatus.REJECTED,
                0,
                1,
                List.of()
        );
        InMemoryTicketRepository ticketRepository = new InMemoryTicketRepository(Optional.of(rejectedTicket));
        RecordingPlaceBetApplicationService placeBetApplicationService = new RecordingPlaceBetApplicationService();
        StalePoolRequestedSagaReconciliationService reconciliationService = new StalePoolRequestedSagaReconciliationService(
                sagaRepository,
                ticketRepository,
                placeBetApplicationService,
                Clock.fixed(now, ZoneOffset.UTC)
        );
        StalePoolRequestedSagaReconciler reconciler = new StalePoolRequestedSagaReconciler(
                reconciliationService,
                true,
                false,
                java.time.Duration.ofMinutes(15),
                10
        );

        reconciler.reconcile();

        assertEquals(1, placeBetApplicationService.invocations);
        assertEquals("POOL_REQUEST_TIMEOUT", placeBetApplicationService.lastReason);
    }

    private BetPlacementSaga staleSaga(Instant updatedAt) {
        BetSelectionDescriptor selection = new BetSelectionDescriptor(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(1L),
                1,
                java.util.Map.of("runner", "1")
        );
        BetDescriptor descriptor = new BetDescriptor(
                "bet-1",
                "pool-1",
                BigDecimal.ONE,
                BigDecimal.TEN,
                1,
                BigDecimal.TEN,
                selection
        );
        Instant createdAt = updatedAt.minusSeconds(60);
        return new BetPlacementSaga(
                "req-1",
                "ticket-1",
                "corr-1",
                "acct-1",
                "wallet-1",
                "ONLINE",
                "HKD",
                List.of(descriptor),
                BetPlacementSagaStatus.POOL_REQUESTED,
                BigDecimal.TEN,
                createdAt,
                updatedAt,
                createdAt,
                null
        );
    }

    private static final class InMemorySagaRepository implements BetPlacementSagaRepository {
        private final List<BetPlacementSaga> stale;
        private final java.util.ArrayList<BetPlacementSaga> saved = new java.util.ArrayList<>();

        private InMemorySagaRepository(BetPlacementSaga saga) {
            this.stale = List.of(saga);
        }

        @Override
        public void save(BetPlacementSaga saga) {
            saved.add(saga);
        }

        @Override
        public Optional<BetPlacementSaga> findByRequestId(String requestId) {
            return Optional.empty();
        }

        @Override
        public Optional<BetPlacementSaga> findByTicketId(String ticketId) {
            return Optional.empty();
        }

        @Override
        public List<BetPlacementSaga> findStalePoolRequested(Instant cutoffInclusive, int limit) {
            return stale;
        }
    }

    private static final class InMemoryTicketRepository implements TicketRepository {
        private final Optional<WageringTicket> ticket;

        private InMemoryTicketRepository(Optional<WageringTicket> ticket) {
            this.ticket = ticket;
        }

        @Override
        public void save(WageringTicket ticket) {
        }

        @Override
        public Optional<WageringTicket> findByTicketId(String ticketId) {
            return ticket;
        }

        @Override
        public Optional<WageringTicket> findByRequestId(String requestId) {
            return Optional.empty();
        }

        @Override
        public Optional<WageringTicket> findByCorrelationId(String correlationId) {
            return Optional.empty();
        }

        @Override
        public Optional<WageringTicket> findByBetId(String betId) {
            return Optional.empty();
        }

        @Override
        public List<WageringTicket> findByAccountId(String accountId, int page, int size) {
            return List.of();
        }

        @Override
        public long countByAccountId(String accountId) {
            return 0;
        }
    }

    private static final class RecordingPlaceBetApplicationService extends PlaceBetApplicationService {
        private int invocations = 0;
        private String lastReason;

        private RecordingPlaceBetApplicationService() {
            super(
                    request -> {
                        throw new UnsupportedOperationException();
                    },
                    new NoopTicketRepository(),
                    new NoopSagaRepository(),
                    new NoopEventGateway(),
                    poolId -> null,
                    Clock.systemUTC(),
                    new NoopIdempotencyRepository(),
                    java.time.Duration.ZERO
            );
        }

        @Override
        public boolean requestTimeoutRefund(BetPlacementSaga saga, Instant occurredAt, String reason) {
            invocations++;
            lastReason = reason;
            return true;
        }
    }

    private static final class NoopSagaRepository implements BetPlacementSagaRepository {
        @Override
        public void save(BetPlacementSaga saga) {
        }

        @Override
        public Optional<BetPlacementSaga> findByRequestId(String requestId) {
            return Optional.empty();
        }

        @Override
        public Optional<BetPlacementSaga> findByTicketId(String ticketId) {
            return Optional.empty();
        }
    }

    private static final class NoopTicketRepository implements TicketRepository {
        @Override
        public void save(WageringTicket ticket) {
        }

        @Override
        public Optional<WageringTicket> findByTicketId(String ticketId) {
            return Optional.empty();
        }

        @Override
        public Optional<WageringTicket> findByRequestId(String requestId) {
            return Optional.empty();
        }

        @Override
        public Optional<WageringTicket> findByCorrelationId(String correlationId) {
            return Optional.empty();
        }

        @Override
        public Optional<WageringTicket> findByBetId(String betId) {
            return Optional.empty();
        }

        @Override
        public List<WageringTicket> findByAccountId(String accountId, int page, int size) {
            return List.of();
        }

        @Override
        public long countByAccountId(String accountId) {
            return 0;
        }
    }

    private static final class NoopEventGateway implements com.zero.wagering.domain.application.service.WageringEventGateway {
        @Override
        public void publishBetRequested(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.bets.BetPlacementRequestedData> envelope) {
        }

        @Override
        public void publishBetPlaced(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.bets.BetPlacedData> envelope) {
        }

        @Override
        public void publishRollBetPlaced(com.zero.common.domain.events.EventEnvelope<java.util.Map<String, Object>> envelope) {
        }

        @Override
        public void publishPoolRegistrationRequested(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.bets.PoolRegistrationRequestedData> envelope) {
        }

        @Override
        public void publishWalletDebitRequested(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.wallet.WalletDebitRequestedData> envelope) {
        }

        @Override
        public void publishWalletRefundRequested(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.wallet.WalletRefundRequestedData> envelope) {
        }

        @Override
        public void publishTicketIssued(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.ticket.TicketIssuedData> envelope) {
        }

        @Override
        public void publishTicketUpdated(com.zero.common.domain.events.EventEnvelope<com.zero.common.domain.events.ticket.TicketUpdatedData> envelope) {
        }
    }

    private static final class NoopIdempotencyRepository implements com.zero.wagering.domain.application.service.IdempotencyRecordRepository {
        @Override
        public boolean reserve(String requestId, String accountId, Instant expiresAt) {
            return false;
        }

        @Override
        public Optional<com.zero.wagering.domain.application.service.IdempotencyRecord> find(String requestId, String accountId) {
            return Optional.empty();
        }

        @Override
        public void update(String requestId, String accountId, String ticketId, TicketStatus status, Instant updatedAt) {
        }
    }
}
