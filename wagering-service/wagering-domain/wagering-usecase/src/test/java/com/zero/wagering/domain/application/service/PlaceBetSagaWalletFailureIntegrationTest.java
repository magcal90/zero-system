package com.zero.wagering.domain.application.service;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PlaceBetSagaWalletFailureIntegrationTest {

    private static final Instant NOW = Instant.parse("2025-01-01T00:00:00Z");

    private InMemoryTicketRepository ticketRepository;
    private RecordingSagaRepository sagaRepository;
    private RecordingWageringEventGateway wageringEventGateway;
    private PlaceBetApplicationService wageringService;

    @BeforeEach
    void setUp() {
        ticketRepository = new InMemoryTicketRepository();
        sagaRepository = new RecordingSagaRepository();
        wageringEventGateway = new RecordingWageringEventGateway();
        wageringService = new PlaceBetApplicationService(
                new com.zero.wagering.domain.core.DefaultBetPlacementService(Clock.fixed(NOW, ZoneOffset.UTC)),
                ticketRepository,
                sagaRepository,
                wageringEventGateway,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void sagaFailsWhenWalletInsufficientFunds() {
        assertSagaFailureReason("request-insufficient", "acct-insufficient", "INSUFFICIENT_FUNDS");
    }

    @Test
    void sagaFailsWhenAccountMismatch() {
        assertSagaFailureReason("request-account", "acct-mismatch", "ACCOUNT_MISMATCH");
    }

    @Test
    void sagaFailsWhenCurrencyMismatch() {
        assertSagaFailureReason("request-currency", "acct-currency", "CURRENCY_MISMATCH");
    }

    private void assertSagaFailureReason(String requestId, String accountId, String failureReason) {
        PlaceBetCommand command = sampleCommand(requestId, accountId);
        PlaceBetResult pending = wageringService.placeBet(command);
        assertThat(pending.status()).isEqualTo(TicketStatus.PENDING);

        emitWalletFailure(failureReason);

        BetPlacementSaga updated = sagaRepository.findByTicketId(pending.ticketId()).orElseThrow();
        assertThat(updated.status()).isEqualTo(BetPlacementSagaStatus.DEBIT_FAILED);
        assertThat(updated.failureReason()).isEqualTo(failureReason);

        PlaceBetResult rejected = wageringService.placeBet(command);
        assertThat(rejected.status()).isEqualTo(TicketStatus.REJECTED);
    }

    private void emitWalletFailure(String reason) {
        assertThat(wageringEventGateway.walletDebitRequestedEvents)
                .as("Expected account.wallet.debit-requested.v1 to be emitted")
                .isNotEmpty();

        EventEnvelope<WalletDebitRequestedData> debitEnvelope = wageringEventGateway.walletDebitRequestedEvents.remove(0);
        WalletDebitRequestedData payload = debitEnvelope.payload();
        WalletDebitFailedData failedData = new WalletDebitFailedData(
                payload.walletId(),
                payload.amount(),
                payload.referenceId(),
                reason
        );

        EventEnvelope<WalletDebitFailedData> failureEnvelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.debit-failed.v1",
                "v1",
                debitEnvelope.timestamp(),
                debitEnvelope.correlationId(),
                "wallet-service",
                failedData
        );

        sagaRepository.findByTicketId(failedData.referenceId())
                .ifPresent(saga -> wageringService.markBetFailed(saga, failureEnvelope.timestamp(), failedData.reason()));
    }

    private PlaceBetCommand sampleCommand(String requestId, String accountId) {
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                1,
                Map.of()
        );
        BetEntryCommand entry = new BetEntryCommand(
                null,
                "pool-1",
                BigDecimal.ONE,
                BigDecimal.valueOf(5),
                1,
                BigDecimal.valueOf(5),
                selection
        );
        return new PlaceBetCommand(
                null,
                requestId,
                null,
                accountId,
                "RETAIL_TERMINAL",
                "HKD",
                List.of(entry)
        );
    }

    private static final class InMemoryTicketRepository implements TicketRepository {

        private final Map<String, WageringTicket> byTicketId = new HashMap<>();
        private final Map<String, WageringTicket> byRequestId = new HashMap<>();

        @Override
        public void save(WageringTicket ticket) {
            byTicketId.put(ticket.ticketId(), ticket);
            if (ticket.requestId() != null) {
                byRequestId.put(ticket.requestId(), ticket);
            }
        }

        @Override
        public Optional<WageringTicket> findByTicketId(String ticketId) {
            return Optional.ofNullable(byTicketId.get(ticketId));
        }

        @Override
        public Optional<WageringTicket> findByRequestId(String requestId) {
            return Optional.ofNullable(byRequestId.get(requestId));
        }

        @Override
        public Optional<WageringTicket> findByCorrelationId(String correlationId) {
            return byTicketId.values().stream()
                    .filter(ticket -> correlationId != null && correlationId.equals(ticket.correlationId()))
                    .findFirst();
        }

        @Override
        public Optional<WageringTicket> findByBetId(String betId) {
            return byTicketId.values().stream()
                    .filter(ticket -> ticket.acceptedBets().stream().anyMatch(bet -> bet.betId().equals(betId)))
                    .findFirst();
        }

        @Override
        public List<WageringTicket> findByAccountId(String accountId, int page, int size) {
            List<WageringTicket> filtered = byTicketId.values().stream()
                    .filter(ticket -> ticket.accountId().equals(accountId))
                    .toList();
            int normalizedPage = Math.max(0, page);
            int pageSize = Math.max(1, size);
            int fromIndex = Math.min(normalizedPage * pageSize, filtered.size());
            int toIndex = Math.min(fromIndex + pageSize, filtered.size());
            return filtered.subList(fromIndex, toIndex);
        }

        @Override
        public long countByAccountId(String accountId) {
            return byTicketId.values().stream()
                    .filter(ticket -> ticket.accountId().equals(accountId))
                    .count();
        }
    }

    private static final class RecordingSagaRepository implements BetPlacementSagaRepository {

        private final Map<String, BetPlacementSaga> byRequestId = new HashMap<>();
        private final Map<String, BetPlacementSaga> byTicketId = new HashMap<>();

        @Override
        public void save(BetPlacementSaga saga) {
            byRequestId.put(saga.requestId(), saga);
            byTicketId.put(saga.ticketId(), saga);
        }

        @Override
        public Optional<BetPlacementSaga> findByRequestId(String requestId) {
            return Optional.ofNullable(byRequestId.get(requestId));
        }

        @Override
        public Optional<BetPlacementSaga> findByTicketId(String ticketId) {
            return Optional.ofNullable(byTicketId.get(ticketId));
        }
    }

    private static final class RecordingWageringEventGateway implements WageringEventGateway {

        private final List<EventEnvelope<BetPlacementRequestedData>> betRequestedEvents = new ArrayList<>();
        private final List<EventEnvelope<WalletDebitRequestedData>> walletDebitRequestedEvents = new ArrayList<>();
        private final List<EventEnvelope<WalletRefundRequestedData>> walletRefundRequestedEvents = new ArrayList<>();
        private final List<EventEnvelope<PoolRegistrationRequestedData>> poolRegistrationRequestedEvents = new ArrayList<>();

        @Override
        public void publishBetRequested(EventEnvelope<BetPlacementRequestedData> envelope) {
            betRequestedEvents.add(envelope);
        }

        @Override
        public void publishBetPlaced(EventEnvelope<BetPlacedData> envelope) {
            // not required for these scenarios
        }

        @Override
        public void publishRollBetPlaced(EventEnvelope<Map<String, Object>> envelope) {
            // not required for these scenarios
        }

        @Override
        public void publishWalletDebitRequested(EventEnvelope<WalletDebitRequestedData> envelope) {
            walletDebitRequestedEvents.add(envelope);
        }

        @Override
        public void publishPoolRegistrationRequested(EventEnvelope<PoolRegistrationRequestedData> envelope) {
            poolRegistrationRequestedEvents.add(envelope);
        }

        @Override
        public void publishWalletRefundRequested(EventEnvelope<WalletRefundRequestedData> envelope) {
            walletRefundRequestedEvents.add(envelope);
        }

        @Override
        public void publishTicketIssued(EventEnvelope<TicketIssuedData> envelope) {
            // not required for failure path tests
        }

        @Override
        public void publishTicketUpdated(EventEnvelope<com.zero.common.domain.events.ticket.TicketUpdatedData> envelope) {
            // not used in failure scenarios
        }
    }
}
