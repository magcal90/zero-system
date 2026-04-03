package com.zero.wagering.domain.application.service;

import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import com.zero.wallet.domain.application.service.DebitWalletCommand;
import com.zero.wallet.domain.application.service.WalletAccountMismatchException;
import com.zero.wallet.domain.application.service.WalletApplicationService;
import com.zero.wallet.domain.application.service.WalletEventGateway;
import com.zero.wallet.domain.application.service.WalletOperationResult;
import com.zero.wallet.domain.application.service.WalletRepository;
import com.zero.wallet.domain.core.Wallet;
import com.zero.wallet.domain.core.WalletInsufficientFundsException;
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
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class PlaceBetSagaWalletFailureIntegrationTest {

    private static final Instant NOW = Instant.parse("2025-01-01T00:00:00Z");

    private InMemoryTicketRepository ticketRepository;
    private RecordingSagaRepository sagaRepository;
    private RecordingWageringEventGateway wageringEventGateway;
    private PlaceBetApplicationService wageringService;

    private InMemoryWalletRepository walletRepository;
    private RecordingWalletEventGateway walletEventGateway;
    private WalletApplicationService walletService;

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

        walletRepository = new InMemoryWalletRepository();
        walletEventGateway = new RecordingWalletEventGateway();
        walletService = new WalletApplicationService(walletRepository, walletEventGateway);

    }

    @Test
    void sagaFailsWhenWalletInsufficientFunds() {
        PlaceBetCommand command = sampleCommand("request-insufficient", "acct-insufficient");
        PlaceBetResult pending = wageringService.placeBet(command);
        assertThat(pending.status()).isEqualTo(TicketStatus.PENDING);

        WalletDebitRequestedData debitRequest = wageringEventGateway.walletDebitRequestedEvents.get(0).payload();
        walletRepository.save(Wallet.restore(
                debitRequest.walletId(),
                debitRequest.accountId(),
                debitRequest.currency(),
                BigDecimal.ZERO,
                List.of()
        ));

        DebitWalletCommand debitCommand = toDebitCommand(debitRequest, wageringEventGateway.walletDebitRequestedEvents.get(0).correlationId());
        assertThatExceptionOfType(WalletInsufficientFundsException.class).isThrownBy(() -> walletService.debit(debitCommand));

        propagateWalletFailure();

        BetPlacementSaga updated = sagaRepository.findByTicketId(pending.ticketId()).orElseThrow();
        assertThat(updated.status()).isEqualTo(BetPlacementSagaStatus.DEBIT_FAILED);
        assertThat(updated.failureReason()).isEqualTo("INSUFFICIENT_FUNDS");

        PlaceBetResult rejected = wageringService.placeBet(command);
        assertThat(rejected.status()).isEqualTo(TicketStatus.REJECTED);
    }

    @Test
    void sagaFailsWhenAccountMismatch() {
        PlaceBetCommand command = sampleCommand("request-account", "acct-mismatch");
        PlaceBetResult pending = wageringService.placeBet(command);
        assertThat(pending.status()).isEqualTo(TicketStatus.PENDING);

        EventEnvelope<WalletDebitRequestedData> debitEnvelope = wageringEventGateway.walletDebitRequestedEvents.get(0);
        WalletDebitRequestedData debitRequest = debitEnvelope.payload();
        walletRepository.save(Wallet.restore(
                debitRequest.walletId(),
                "different-account",
                debitRequest.currency(),
                BigDecimal.valueOf(50),
                List.of()
        ));

        DebitWalletCommand debitCommand = toDebitCommand(debitRequest, debitEnvelope.correlationId());
        assertThatExceptionOfType(WalletAccountMismatchException.class).isThrownBy(() -> walletService.debit(debitCommand));

        propagateWalletFailure();

        BetPlacementSaga updated = sagaRepository.findByTicketId(pending.ticketId()).orElseThrow();
        assertThat(updated.status()).isEqualTo(BetPlacementSagaStatus.DEBIT_FAILED);
        assertThat(updated.failureReason()).isEqualTo("ACCOUNT_MISMATCH");

        PlaceBetResult rejected = wageringService.placeBet(command);
        assertThat(rejected.status()).isEqualTo(TicketStatus.REJECTED);
    }

    @Test
    void sagaFailsWhenCurrencyMismatch() {
        PlaceBetCommand command = sampleCommand("request-currency", "acct-currency");
        PlaceBetResult pending = wageringService.placeBet(command);
        assertThat(pending.status()).isEqualTo(TicketStatus.PENDING);

        EventEnvelope<WalletDebitRequestedData> debitEnvelope = wageringEventGateway.walletDebitRequestedEvents.get(0);
        WalletDebitRequestedData debitRequest = debitEnvelope.payload();
        walletRepository.save(Wallet.restore(
                debitRequest.walletId(),
                debitRequest.accountId(),
                "USD",
                BigDecimal.valueOf(50),
                List.of()
        ));

        DebitWalletCommand debitCommand = toDebitCommand(debitRequest, debitEnvelope.correlationId());
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> walletService.debit(debitCommand));

        propagateWalletFailure();

        BetPlacementSaga updated = sagaRepository.findByTicketId(pending.ticketId()).orElseThrow();
        assertThat(updated.status()).isEqualTo(BetPlacementSagaStatus.DEBIT_FAILED);
        assertThat(updated.failureReason()).isEqualTo("CURRENCY_MISMATCH");

        PlaceBetResult rejected = wageringService.placeBet(command);
        assertThat(rejected.status()).isEqualTo(TicketStatus.REJECTED);
    }

    private DebitWalletCommand toDebitCommand(WalletDebitRequestedData payload, String correlationId) {
        return new DebitWalletCommand(
                payload.accountId(),
                payload.walletId(),
                payload.amount(),
                payload.referenceId(),
                "AUTOMATED_DEBIT",
                payload.currency(),
                correlationId
        );
    }

    private PlaceBetCommand sampleCommand(String requestId, String accountId) {
        BetSelectionCommand selection = new BetSelectionCommand(
                com.zero.common.domain.bets.BetPoolType.WIN,
                com.zero.common.domain.bets.SelectionFormat.SIMPLE,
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

    private void propagateWalletFailure() {
        assertThat(walletEventGateway.debitFailedEvents.size() > 0).as("Expected account.wallet.debit-failed.v1 to be emitted").isTrue();
        walletEventGateway.debitFailedEvents.forEach(event ->
                sagaRepository.findByTicketId(event.payload().referenceId())
                        .ifPresent(saga -> wageringService.markBetFailed(saga, event.timestamp(), event.payload().reason()))
        );
        walletEventGateway.debitFailedEvents.clear();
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

    private static final class InMemoryWalletRepository implements WalletRepository {

        private final Map<String, Wallet> storage = new HashMap<>();

        @Override
        public Optional<Wallet> findByWalletId(String walletId) {
            return Optional.ofNullable(storage.get(walletId));
        }

        @Override
        public Optional<Wallet> findByAccountId(String accountId) {
            return storage.values().stream()
                    .filter(wallet -> wallet.accountId().equals(accountId))
                    .findFirst();
        }

        @Override
        public void save(Wallet wallet) {
            storage.put(wallet.walletId(), wallet);
        }
    }

    private static final class RecordingWalletEventGateway implements WalletEventGateway {

        private final List<EventEnvelope<com.zero.common.domain.events.wallet.WalletDebitedData>> debitedEvents = new ArrayList<>();
        private final List<EventEnvelope<WalletDebitFailedData>> debitFailedEvents = new ArrayList<>();

        @Override
        public void publishWalletDebited(EventEnvelope<com.zero.common.domain.events.wallet.WalletDebitedData> envelope) {
            debitedEvents.add(envelope);
        }

        @Override
        public void publishWalletCredited(EventEnvelope<com.zero.common.domain.events.wallet.WalletCreditedData> envelope) {
            // not used
        }

        @Override
        public void publishWalletRefunded(EventEnvelope<com.zero.common.domain.events.wallet.WalletRefundedData> envelope) {
            // not used
        }

        @Override
        public void publishWalletDebitFailed(EventEnvelope<WalletDebitFailedData> envelope) {
            debitFailedEvents.add(envelope);
        }
    }
}
