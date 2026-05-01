package com.zero.wagering.domain.application.service;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.common.domain.events.bets.BetRejectedReason;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import com.zero.common.domain.events.ticket.TicketUpdatedData;
import com.zero.wagering.domain.core.BetPlacementService;
import com.zero.wagering.domain.core.DefaultBetPlacementService;
import com.zero.wagering.domain.core.BetPlacementRequest;
import com.zero.wagering.domain.core.BetPlacementResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class PlaceBetApplicationServiceTest {

    private static final Instant NOW = Instant.parse("2025-01-01T00:00:00Z");
    private static final Pattern ULID_PATTERN = Pattern.compile("^[0-9A-HJKMNP-TV-Z]{26}$");

    private RecordingTicketRepository ticketRepository;
    private RecordingSagaRepository sagaRepository;
    private RecordingEventGateway eventGateway;
    private StubPoolAvailabilityService poolAvailabilityService;
    private IdempotencyRecordRepository idempotencyRecordRepository;
    private PlaceBetApplicationService service;

    @BeforeEach
    void setUp() {
        ticketRepository = new RecordingTicketRepository();
        sagaRepository = new RecordingSagaRepository();
        eventGateway = new RecordingEventGateway();
        poolAvailabilityService = new StubPoolAvailabilityService();
        idempotencyRecordRepository = new InMemoryIdempotencyRepository();
        BetPlacementService placementService = new DefaultBetPlacementService(Clock.fixed(NOW, ZoneOffset.UTC));
        service = new PlaceBetApplicationService(
                placementService,
                ticketRepository,
                sagaRepository,
                eventGateway,
                poolAvailabilityService,
                Clock.fixed(NOW, ZoneOffset.UTC),
                idempotencyRecordRepository,
                Duration.ZERO
        );
    }

    @Test
    void placeBetCreatesPendingSagaAndPublishesEvents() {
        PlaceBetCommand command = sampleCommand();

        PlaceBetResult result = service.placeBet(command);

        assertThat(result.status()).isEqualTo(TicketStatus.PENDING);
        assertThat(result.acceptedCount()).isEqualTo(0);
        assertThat(result.acceptedBets().isEmpty()).isTrue();

        assertThat(eventGateway.betRequestedEvents.isEmpty()).isTrue();
        assertThat(eventGateway.walletDebitRequested).isNotNull();
        assertThat(eventGateway.poolRegisterRequestedEvents.size()).isEqualTo(1);
        assertThat(eventGateway.betPlacedEvents.size()).isEqualTo(1);
        assertThat(eventGateway.rollBetPlacedEvents.isEmpty()).isTrue();

        BetPlacementSaga savedSaga = sagaRepository.sagasByRequest.get(command.requestId());
        assertThat(savedSaga).isNotNull();
        assertThat(savedSaga.status()).isEqualTo(BetPlacementSagaStatus.POOL_REQUESTED);
        assertThat(savedSaga.ticketId()).isEqualTo(result.ticketId());
        assertThat(savedSaga.betDescriptors().size()).isEqualTo(1);
    }

    @Test
    void duplicateRequestReturnsSameTicketAndPendingStatus() {
        PlaceBetCommand command = sampleCommand();

        PlaceBetResult first = service.placeBet(command);
        PlaceBetResult second = service.placeBet(command);

        assertThat(second.ticketId()).isEqualTo(first.ticketId());
        assertThat(second.status()).isEqualTo(TicketStatus.PENDING);
        assertThat(eventGateway.betRequestedEvents.isEmpty()).isTrue();
    }

    @Test
    void retriesWalletDebitDispatchWhenPreviousPublishFailed() {
        PlaceBetCommand command = sampleCommand();
        eventGateway.failNextWalletDebitPublish = true;

        assertThatExceptionOfType(RuntimeException.class).isThrownBy(() -> service.placeBet(command));
        BetPlacementSaga pendingSaga = sagaRepository.sagasByRequest.get(command.requestId());
        assertThat(pendingSaga).isNotNull();
        assertThat(pendingSaga.status()).isEqualTo(BetPlacementSagaStatus.PENDING_DEBIT);

        PlaceBetResult resumed = service.placeBet(command);

        assertThat(resumed.status()).isEqualTo(TicketStatus.PENDING);
        BetPlacementSaga resumedSaga = sagaRepository.sagasByRequest.get(command.requestId());
        assertThat(resumedSaga.status()).isEqualTo(BetPlacementSagaStatus.DEBIT_REQUESTED);
        assertThat(eventGateway.walletDebitRequestedPublishAttempts).isEqualTo(2);
    }

    @Test
    void retriesPoolRegistrationWhenFirstPostDebitAttemptFailed() {
        PlaceBetCommand command = sampleCommand();
        eventGateway.failNextPoolRegistrationPublish = true;
        assertThatExceptionOfType(RuntimeException.class).isThrownBy(() -> service.placeBet(command));
        BetPlacementSaga midSaga = sagaRepository.sagasByRequest.get(command.requestId());
        assertThat(midSaga.status()).isEqualTo(BetPlacementSagaStatus.DEBIT_REQUESTED);

        service.placeBet(command);
        assertThat(eventGateway.poolRegisterRequestedEvents.size()).isEqualTo(0);
        BetPlacementSaga updated = sagaRepository.sagasByRequest.get(command.requestId());
        assertThat(updated.status()).isEqualTo(BetPlacementSagaStatus.DEBIT_REQUESTED);
    }

    @Test
    void placeBetPublishesFromDescriptorsWhenSecondPlacementEvaluationReturnsEmpty() {
        RecordingTicketRepository localTicketRepository = new RecordingTicketRepository();
        RecordingSagaRepository localSagaRepository = new RecordingSagaRepository();
        RecordingEventGateway localEventGateway = new RecordingEventGateway();
        StubPoolAvailabilityService localPoolAvailabilityService = new StubPoolAvailabilityService();
        InMemoryIdempotencyRepository localIdempotency = new InMemoryIdempotencyRepository();
        BetPlacementService twoPhaseService = new BetPlacementService() {
            private int invocation = 0;

            @Override
            public BetPlacementResult placeTicket(BetPlacementRequest request) {
                invocation++;
                if (invocation == 1) {
                    return new DefaultBetPlacementService(Clock.fixed(NOW, ZoneOffset.UTC))
                            .placeTicket(request);
                }
                return new BetPlacementResult(List.of());
            }
        };

        PlaceBetApplicationService localService = new PlaceBetApplicationService(
                twoPhaseService,
                localTicketRepository,
                localSagaRepository,
                localEventGateway,
                localPoolAvailabilityService,
                Clock.fixed(NOW, ZoneOffset.UTC),
                localIdempotency,
                Duration.ZERO
        );

        PlaceBetCommand command = sampleCommand();
        PlaceBetResult result = localService.placeBet(command);

        assertThat(result.status()).isEqualTo(TicketStatus.PENDING);
        assertThat(localEventGateway.poolRegisterRequestedEvents.size()).isEqualTo(1);
        assertThat(localEventGateway.betPlacedEvents.size()).isEqualTo(1);
        assertThat(localEventGateway.rollBetPlacedEvents.isEmpty()).isTrue();
        assertThat(localSagaRepository.sagasByRequest.get(command.requestId()).status()).isEqualTo(BetPlacementSagaStatus.POOL_REQUESTED);
    }

    @Test
    void placeBetPublishesRollBetPlacedForRollWinBets() {
        PlaceBetCommand command = rollWinCommand();

        PlaceBetResult result = service.placeBet(command);

        assertThat(result.status()).isEqualTo(TicketStatus.PENDING);
        assertThat(eventGateway.rollBetPlacedEvents.size()).isEqualTo(1);
        assertThat(eventGateway.poolRegisterRequestedEvents.size()).isEqualTo(1);
        EventEnvelope<Map<String, Object>> rollBetEnvelope = eventGateway.rollBetPlacedEvents.getFirst();
        EventEnvelope<PoolRegistrationRequestedData> poolRegistrationEnvelope = eventGateway.poolRegisterRequestedEvents.getFirst();
        assertThat(rollBetEnvelope.eventType()).isEqualTo("roll-bet.placed.v1");
        assertThat(rollBetEnvelope.correlationId()).isEqualTo("corr-roll");
        assertThat(rollBetEnvelope.payload().get("rollBetId")).isNotNull();
        assertThat(poolRegistrationEnvelope.correlationId()).isEqualTo(rollBetEnvelope.payload().get("rollBetId"));
        assertThat(rollBetEnvelope.payload().get("betId")).isEqualTo("bet-roll-1");
        assertThat(rollBetEnvelope.payload().get("totalLegs")).isEqualTo(3);
    }

    @Test
    void completeBetAfterWalletDebitPublishesPoolRegistrationAndMarksSagaAwaitingPool() {
        PlaceBetCommand command = sampleCommand();
        service.placeBet(command);

        BetPlacementSaga saga = sagaRepository.sagasByRequest.get(command.requestId());
        WalletDebitedData walletDebited = new WalletDebitedData(
                "wallet-test",
                "acct-1",
                "txn-1",
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(95),
                "HKD",
                saga.ticketId(),
                NOW.plusSeconds(1)
        );
        service.completeBetAfterWalletDebit(saga, walletDebited, NOW.plusSeconds(5));

        assertThat(eventGateway.poolRegisterRequestedEvents.size()).isEqualTo(1);
        assertThat(eventGateway.betPlacedEvents.size()).isEqualTo(1);

        BetPlacementSaga updated = sagaRepository.sagasByRequest.get(command.requestId());
        assertThat(updated.status()).isEqualTo(BetPlacementSagaStatus.POOL_REQUESTED);
        assertThat(ticketRepository.ticketsById.isEmpty()).isTrue();
    }

    @Test
    void handlePoolRegisterAcceptedFinalisesTicketAndPublishesUpdate() {
        PlaceBetCommand command = sampleCommand();
        PlaceBetResult pending = service.placeBet(command);
        BetPlacementSaga saga = sagaRepository.sagasByRequest.get(command.requestId());

        WalletDebitedData walletDebited = new WalletDebitedData(
                "wallet-test",
                "acct-1",
                "txn-1",
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(95),
                "HKD",
                pending.ticketId(),
                NOW.plusSeconds(1)
        );
        service.completeBetAfterWalletDebit(saga, walletDebited, NOW.plusSeconds(2));

        BetRegisteredData betRegistered = new BetRegisteredData(
                saga.betDescriptors().get(0).betId(),
                saga.ticketId(),
                saga.betDescriptors().get(0).poolId(),
                saga.accountId(),
                BigDecimal.valueOf(5),
                1,
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(5),
                saga.currency(),
                NOW.plusSeconds(3)
        );

        service.handlePoolRegisterAccepted(betRegistered, NOW.plusSeconds(4));

        WageringTicket ticket = ticketRepository.ticketsById.get(pending.ticketId());
        assertThat(ticket).isNotNull();
        assertThat(ticket.status()).isEqualTo(TicketStatus.ACCEPTED);
        assertThat(ticket.acceptedCount()).isEqualTo(1);
        assertThat(eventGateway.ticketUpdatedEvents.size()).isEqualTo(1);
        assertThat(eventGateway.ticketIssuedEvents.size()).isEqualTo(1);
        TicketUpdatedData payload = eventGateway.ticketUpdatedEvents.get(0).payload();
        assertThat(payload.ticketId()).isEqualTo(ticket.ticketId());
        assertThat(payload.status()).isEqualTo("ACCEPTED");

        BetPlacementSaga completed = sagaRepository.sagasByRequest.get(command.requestId());
        assertThat(completed.status()).isEqualTo(BetPlacementSagaStatus.COMPLETED);
    }

    @Test
    void placeBetFailsWhenPoolClosed() {
        poolAvailabilityService.addStatus("pool-1", false);
        PlaceBetCommand command = sampleCommand();

        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(() -> service.placeBet(command));
    }

    @Test
    void placeBetDerivesStakeFieldsFromBetTypeAndSelectionBeforeWalletDebitDispatch() {
        PlaceBetCommand command = commandWithMismatchedDerivedStakeFields();

        service.placeBet(command);

        BetPlacementSaga saga = sagaRepository.sagasByRequest.get(command.requestId());
        assertThat(saga).isNotNull();
        assertThat(saga.totalStake()).isEqualByComparingTo(BigDecimal.valueOf(15));
        assertThat(saga.betDescriptors().getFirst().baseStake()).isEqualByComparingTo(BigDecimal.valueOf(5));
        assertThat(saga.betDescriptors().getFirst().combinationsCount()).isEqualTo(3);
        assertThat(saga.betDescriptors().getFirst().selection().lineCount()).isNull();
        assertThat(eventGateway.walletDebitRequested.payload().amount()).isEqualByComparingTo(BigDecimal.valueOf(15));
    }

    @Test
    void handlePoolRegisterRejectedRequestsRefundAndMarksTicketRejected() {
        PlaceBetCommand command = sampleCommand();
        PlaceBetResult pending = service.placeBet(command);

        BetPlacementSaga saga = sagaRepository.sagasByRequest.get(command.requestId());
        BetRejectedData betRejected = new BetRejectedData(
                saga.betDescriptors().get(0).betId(),
                saga.ticketId(),
                saga.accountId(),
                saga.betDescriptors().get(0).poolId(),
                BetRejectedReason.POOL_CLOSED,
                "Pool locked",
                NOW.plusSeconds(3)
        );

        service.handlePoolRegisterRejected(betRejected, NOW.plusSeconds(3));

        assertThat(eventGateway.walletRefundRequestedEvents.size()).isEqualTo(1);
        assertThat(eventGateway.walletRefundRequestedEvents.get(0).payload().referenceId()).isEqualTo("refund:%s:%s".formatted(saga.ticketId(), saga.betDescriptors().get(0).betId()));
        assertThat(ticketRepository.ticketsById.get(pending.ticketId()).status()).isEqualTo(TicketStatus.REJECTED);
        BetPlacementSaga updated = sagaRepository.sagasByRequest.get(command.requestId());
        assertThat(updated.status()).isEqualTo(BetPlacementSagaStatus.DEBIT_FAILED);
    }

    @Test
    void finalizeAfterWalletRefundUpdatesTicketAndPublishesEvent() {
        PlaceBetCommand command = sampleCommand();
        PlaceBetResult pending = service.placeBet(command);

        BetPlacementSaga saga = sagaRepository.sagasByRequest.get(command.requestId());
        BetRejectedData betRejected = new BetRejectedData(
                saga.betDescriptors().get(0).betId(),
                saga.ticketId(),
                saga.accountId(),
                saga.betDescriptors().get(0).poolId(),
                BetRejectedReason.POOL_CLOSED,
                "Pool locked",
                NOW.plusSeconds(3)
        );
        service.handlePoolRegisterRejected(betRejected, NOW.plusSeconds(3));

        BetPlacementSaga failedSaga = sagaRepository.sagasByRequest.get(command.requestId());
        WalletRefundedData walletRefunded = new WalletRefundedData(
                "wallet-test",
                saga.accountId(),
                "txn-2",
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(95),
                "HKD",
                "refund:%s:%s".formatted(saga.ticketId(), saga.betDescriptors().get(0).betId()),
                "POOL_CLOSED",
                NOW.plusSeconds(6)
        );

        service.finalizeAfterWalletRefund(failedSaga, walletRefunded, NOW.plusSeconds(10));

        WageringTicket updatedTicket = ticketRepository.ticketsById.get(pending.ticketId());
        assertThat(updatedTicket.status()).isEqualTo(TicketStatus.REJECTED);
        assertThat(eventGateway.ticketUpdatedEvents.size()).isEqualTo(1);
        TicketUpdatedData payload = eventGateway.ticketUpdatedEvents.get(0).payload();
        assertThat(payload.ticketId()).isEqualTo(saga.ticketId());
        assertThat(payload.status()).isEqualTo("REJECTED");
        assertThat(payload.refundAmount()).isEqualTo(BigDecimal.valueOf(5));
        assertThat(payload.currency()).isEqualTo("HKD");
    }

    @Test
    void requestTimeoutRefundMarksFailedAndPublishesRefund() {
        PlaceBetCommand command = sampleCommand();
        service.placeBet(command);
        BetPlacementSaga saga = sagaRepository.sagasByRequest.get(command.requestId());

        boolean requested = service.requestTimeoutRefund(saga, NOW.plusSeconds(20), "POOL_REQUEST_TIMEOUT");

        assertThat(requested).isTrue();
        assertThat(eventGateway.walletRefundRequestedEvents.size()).isEqualTo(1);
        BetPlacementSaga updated = sagaRepository.sagasByRequest.get(command.requestId());
        assertThat(updated.status()).isEqualTo(BetPlacementSagaStatus.DEBIT_FAILED);
        assertThat(updated.failureReason()).isEqualTo("POOL_REQUEST_TIMEOUT");
        WageringTicket ticket = ticketRepository.ticketsById.get(command.ticketId());
        assertThat(ticket).isNotNull();
        assertThat(ticket.status()).isEqualTo(TicketStatus.REJECTED);
    }

    @Test
    void placeBetGeneratesUlidForRequestTicketAndBetWhenMissing() {
        PlaceBetApplicationService ulidService = new PlaceBetApplicationService(
                new DefaultBetPlacementService(Clock.fixed(NOW, ZoneOffset.UTC), OpaqueIdGenerator.ulid(Clock.fixed(NOW, ZoneOffset.UTC))),
                ticketRepository,
                sagaRepository,
                eventGateway,
                poolAvailabilityService,
                Clock.fixed(NOW, ZoneOffset.UTC),
                idempotencyRecordRepository,
                Duration.ZERO,
                OpaqueIdGenerator.ulid(Clock.fixed(NOW, ZoneOffset.UTC))
        );

        PlaceBetResult result = ulidService.placeBet(commandWithGeneratedIds());
        BetPlacementSaga saga = sagaRepository.sagasByTicket.get(result.ticketId());

        assertThat(ULID_PATTERN.matcher(result.ticketId()).matches()).as("ticketId should be ULID").isTrue();
        assertThat(ULID_PATTERN.matcher(result.correlationId()).matches()).as("requestId/correlationId should be ULID").isTrue();
        assertThat(saga).isNotNull();
        assertThat(ULID_PATTERN.matcher(saga.requestId()).matches()).as("requestId should be ULID").isTrue();
        assertThat(ULID_PATTERN.matcher(saga.betDescriptors().getFirst().betId()).matches()).as("betId should be ULID").isTrue();
    }

    @Test
    void placeBetPreservesProvidedIdentifiersInUlidMode() {
        PlaceBetApplicationService ulidService = new PlaceBetApplicationService(
                new DefaultBetPlacementService(Clock.fixed(NOW, ZoneOffset.UTC), OpaqueIdGenerator.ulid(Clock.fixed(NOW, ZoneOffset.UTC))),
                ticketRepository,
                sagaRepository,
                eventGateway,
                poolAvailabilityService,
                Clock.fixed(NOW, ZoneOffset.UTC),
                idempotencyRecordRepository,
                Duration.ZERO,
                OpaqueIdGenerator.ulid(Clock.fixed(NOW, ZoneOffset.UTC))
        );
        PlaceBetCommand command = sampleCommand();

        PlaceBetResult result = ulidService.placeBet(command);
        BetPlacementSaga saga = sagaRepository.sagasByRequest.get(command.requestId());

        assertThat(result.ticketId()).isEqualTo(command.ticketId());
        assertThat(result.correlationId()).isEqualTo(command.correlationId());
        assertThat(saga).isNotNull();
        assertThat(saga.betDescriptors().getFirst().betId()).isEqualTo("bet-1");
    }

    @Test
    void placeBetGeneratesOpaqueIdsWhenRequestTicketAndBetIdsAreMissing() {
        RecordingTicketRepository localTicketRepository = new RecordingTicketRepository();
        RecordingSagaRepository localSagaRepository = new RecordingSagaRepository();
        RecordingEventGateway localEventGateway = new RecordingEventGateway();
        StubPoolAvailabilityService localPoolAvailabilityService = new StubPoolAvailabilityService();
        InMemoryIdempotencyRepository localIdempotency = new InMemoryIdempotencyRepository();
        BetPlacementService placementService = new DefaultBetPlacementService(Clock.fixed(NOW, ZoneOffset.UTC));
        AtomicInteger counter = new AtomicInteger(0);
        Supplier<String> idGenerator = () -> "ulid-test-" + counter.incrementAndGet();

        PlaceBetApplicationService localService = new PlaceBetApplicationService(
                placementService,
                localTicketRepository,
                localSagaRepository,
                localEventGateway,
                localPoolAvailabilityService,
                Clock.fixed(NOW, ZoneOffset.UTC),
                localIdempotency,
                Duration.ZERO,
                idGenerator
        );

        PlaceBetCommand command = sampleCommandWithoutOpaqueIds();
        PlaceBetResult result = localService.placeBet(command);

        assertThat(result.ticketId()).isEqualTo("ulid-test-2");
        BetPlacementSaga saga = localSagaRepository.sagasByTicket.get(result.ticketId());
        assertThat(saga).isNotNull();
        assertThat(saga.requestId()).isEqualTo("ulid-test-1");
        assertThat(saga.betDescriptors().getFirst().betId()).isEqualTo("ulid-test-3");
        assertThat(saga.correlationId()).isEqualTo("ulid-test-1");
    }

    private PlaceBetCommand sampleCommand() {
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                null,
                Map.of()
        );
        BetEntryCommand entry = new BetEntryCommand(
                "bet-1",
                "pool-1",
                BigDecimal.ONE,
                BigDecimal.valueOf(5),
                1,
                BigDecimal.valueOf(5),
                selection
        );
        return new PlaceBetCommand(
                "ticket-1",
                "request-" + UUID.randomUUID(),
                "corr-1",
                "acct-1",
                "ONLINE",
                "HKD",
                List.of(entry)
        );
    }

    private PlaceBetCommand sampleCommandWithoutOpaqueIds() {
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                null,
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
                null,
                null,
                "acct-1",
                "ONLINE",
                "HKD",
                List.of(entry)
        );
    }

    private PlaceBetCommand commandWithMismatchedDerivedStakeFields() {
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x7L),
                99,
                Map.of()
        );
        BetEntryCommand entry = new BetEntryCommand(
                "bet-invalid",
                "pool-1",
                BigDecimal.ONE,
                BigDecimal.valueOf(10),
                99,
                BigDecimal.valueOf(4),
                selection
        );
        return new PlaceBetCommand(
                "ticket-invalid",
                "request-invalid",
                "corr-invalid",
                "acct-1",
                "ONLINE",
                "HKD",
                List.of(entry)
        );
    }

    private PlaceBetCommand commandWithGeneratedIds() {
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                1,
                Map.of()
        );
        BetEntryCommand entry = new BetEntryCommand(
                null,
                "pool-generated-1",
                BigDecimal.ONE,
                BigDecimal.valueOf(5),
                1,
                BigDecimal.valueOf(5),
                selection
        );
        return new PlaceBetCommand(
                null,
                null,
                null,
                "acct-generated-1",
                "ONLINE",
                "HKD",
                List.of(entry)
        );
    }

    private PlaceBetCommand rollWinCommand() {
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.ROLL_WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L, 0x2L, 0x4L),
                3,
                Map.of(
                        "rollBetId", UUID.randomUUID().toString(),
                        "totalLegs", "3"
                )
        );
        BetEntryCommand entry = new BetEntryCommand(
                "bet-roll-1",
                "pool-roll-1",
                BigDecimal.ONE,
                BigDecimal.valueOf(5),
                1,
                BigDecimal.valueOf(5),
                selection
        );
        return new PlaceBetCommand(
                "ticket-roll-1",
                "request-roll-" + UUID.randomUUID(),
                "corr-roll",
                "acct-1",
                "ONLINE",
                "HKD",
                List.of(entry)
        );
    }

    private static final class RecordingTicketRepository implements TicketRepository {

        private final Map<String, WageringTicket> ticketsByRequest = new HashMap<>();
        private final Map<String, WageringTicket> ticketsById = new HashMap<>();

        @Override
        public void save(WageringTicket ticket) {
            if (ticket.requestId() != null) {
                ticketsByRequest.put(ticket.requestId(), ticket);
            }
            ticketsById.put(ticket.ticketId(), ticket);
        }

        @Override
        public Optional<WageringTicket> findByTicketId(String ticketId) {
            return Optional.ofNullable(ticketsById.get(ticketId));
        }

        @Override
        public Optional<WageringTicket> findByRequestId(String requestId) {
            return Optional.ofNullable(ticketsByRequest.get(requestId));
        }

        @Override
        public Optional<WageringTicket> findByCorrelationId(String correlationId) {
            return ticketsById.values().stream()
                    .filter(ticket -> correlationId != null && correlationId.equals(ticket.correlationId()))
                    .findFirst();
        }

        @Override
        public Optional<WageringTicket> findByBetId(String betId) {
            return ticketsById.values().stream()
                    .filter(ticket -> ticket.acceptedBets().stream().anyMatch(bet -> bet.betId().equals(betId)))
                    .findFirst();
        }

        @Override
        public List<WageringTicket> findByAccountId(String accountId, int page, int size) {
            List<WageringTicket> filtered = ticketsById.values().stream()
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
            return ticketsById.values().stream()
                    .filter(ticket -> ticket.accountId().equals(accountId))
                    .count();
        }
    }

    private static final class RecordingSagaRepository implements BetPlacementSagaRepository {

        private final Map<String, BetPlacementSaga> sagasByRequest = new HashMap<>();
        private final Map<String, BetPlacementSaga> sagasByTicket = new HashMap<>();

        @Override
        public void save(BetPlacementSaga saga) {
            sagasByRequest.put(saga.requestId(), saga);
            sagasByTicket.put(saga.ticketId(), saga);
        }

        @Override
        public Optional<BetPlacementSaga> findByRequestId(String requestId) {
            return Optional.ofNullable(sagasByRequest.get(requestId));
        }

        @Override
        public Optional<BetPlacementSaga> findByTicketId(String ticketId) {
            return Optional.ofNullable(sagasByTicket.get(ticketId));
        }
    }

    private static final class RecordingEventGateway implements WageringEventGateway {

        private final List<EventEnvelope<BetPlacementRequestedData>> betRequestedEvents = new ArrayList<>();
        private final List<EventEnvelope<BetPlacedData>> betPlacedEvents = new ArrayList<>();
        private final List<EventEnvelope<Map<String, Object>>> rollBetPlacedEvents = new ArrayList<>();
        private final List<EventEnvelope<PoolRegistrationRequestedData>> poolRegisterRequestedEvents = new ArrayList<>();
        private EventEnvelope<WalletDebitRequestedData> walletDebitRequested;
        private int walletDebitRequestedPublishAttempts;
        private boolean failNextWalletDebitPublish;
        private boolean failNextPoolRegistrationPublish;
        private final List<EventEnvelope<WalletRefundRequestedData>> walletRefundRequestedEvents = new ArrayList<>();
        private final List<EventEnvelope<TicketIssuedData>> ticketIssuedEvents = new ArrayList<>();
        private final List<EventEnvelope<TicketUpdatedData>> ticketUpdatedEvents = new ArrayList<>();

        @Override
        public void publishBetRequested(EventEnvelope<BetPlacementRequestedData> envelope) {
            betRequestedEvents.add(envelope);
        }

        @Override
        public void publishBetPlaced(EventEnvelope<BetPlacedData> envelope) {
            betPlacedEvents.add(envelope);
        }

        @Override
        public void publishRollBetPlaced(EventEnvelope<Map<String, Object>> envelope) {
            rollBetPlacedEvents.add(envelope);
        }

        @Override
        public void publishPoolRegistrationRequested(EventEnvelope<PoolRegistrationRequestedData> envelope) {
            if (failNextPoolRegistrationPublish) {
                failNextPoolRegistrationPublish = false;
                throw new RuntimeException("pool registration publish failed");
            }
            poolRegisterRequestedEvents.add(envelope);
        }

        @Override
        public void publishWalletDebitRequested(EventEnvelope<WalletDebitRequestedData> envelope) {
            walletDebitRequestedPublishAttempts++;
            if (failNextWalletDebitPublish) {
                failNextWalletDebitPublish = false;
                throw new RuntimeException("wallet debit publish failed");
            }
            walletDebitRequested = envelope;
        }

        @Override
        public void publishWalletRefundRequested(EventEnvelope<WalletRefundRequestedData> envelope) {
            walletRefundRequestedEvents.add(envelope);
        }

        @Override
        public void publishTicketIssued(EventEnvelope<TicketIssuedData> envelope) {
            ticketIssuedEvents.add(envelope);
        }

        @Override
        public void publishTicketUpdated(EventEnvelope<TicketUpdatedData> envelope) {
            ticketUpdatedEvents.add(envelope);
        }
    }

    private static final class StubPoolAvailabilityService implements PoolAvailabilityService {

        private final Map<String, Boolean> states = new HashMap<>();

        void addStatus(String poolId, boolean accepting) {
            states.put(poolId, accepting);
        }

        @Override
        public PoolAvailabilityStatus getAvailability(String poolId) {
            boolean open = states.getOrDefault(poolId, true);
            return new PoolAvailabilityStatus(poolId, null, open, null);
        }
    }

    private static final class InMemoryIdempotencyRepository implements IdempotencyRecordRepository {

        private final Map<String, IdempotencyRecord> records = new HashMap<>();

        @Override
        public boolean reserve(String requestId, String accountId, Instant expiresAt) {
            return records.putIfAbsent(requestId, new IdempotencyRecord(requestId, accountId, null, null, expiresAt)) == null;
        }

        @Override
        public Optional<IdempotencyRecord> find(String requestId, String accountId) {
            IdempotencyRecord record = records.get(requestId);
            if (record == null || !record.accountId().equals(accountId)) {
                return Optional.empty();
            }
            return Optional.of(record);
        }

        @Override
        public void update(String requestId, String accountId, String ticketId, TicketStatus status, Instant updatedAt) {
            records.put(requestId, new IdempotencyRecord(requestId, accountId, ticketId, status, updatedAt));
        }
    }
}
