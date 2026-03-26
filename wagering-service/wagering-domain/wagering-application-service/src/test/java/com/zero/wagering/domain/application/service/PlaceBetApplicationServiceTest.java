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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

        assertEquals(TicketStatus.PENDING, result.status());
        assertEquals(0, result.acceptedCount());
        assertTrue(result.acceptedBets().isEmpty());

        assertTrue(eventGateway.betRequestedEvents.isEmpty());
        assertNotNull(eventGateway.walletDebitRequested);
        assertEquals(1, eventGateway.poolRegisterRequestedEvents.size());
        assertEquals(1, eventGateway.betPlacedEvents.size());
        assertTrue(eventGateway.rollBetPlacedEvents.isEmpty());

        BetPlacementSaga savedSaga = sagaRepository.sagasByRequest.get(command.requestId());
        assertNotNull(savedSaga);
        assertEquals(BetPlacementSagaStatus.POOL_REQUESTED, savedSaga.status());
        assertEquals(result.ticketId(), savedSaga.ticketId());
        assertEquals(1, savedSaga.betDescriptors().size());
    }

    @Test
    void duplicateRequestReturnsSameTicketAndPendingStatus() {
        PlaceBetCommand command = sampleCommand();

        PlaceBetResult first = service.placeBet(command);
        PlaceBetResult second = service.placeBet(command);

        assertEquals(first.ticketId(), second.ticketId());
        assertEquals(TicketStatus.PENDING, second.status());
        assertTrue(eventGateway.betRequestedEvents.isEmpty());
    }

    @Test
    void retriesWalletDebitDispatchWhenPreviousPublishFailed() {
        PlaceBetCommand command = sampleCommand();
        eventGateway.failNextWalletDebitPublish = true;

        assertThrows(RuntimeException.class, () -> service.placeBet(command));
        BetPlacementSaga pendingSaga = sagaRepository.sagasByRequest.get(command.requestId());
        assertNotNull(pendingSaga);
        assertEquals(BetPlacementSagaStatus.PENDING_DEBIT, pendingSaga.status());

        PlaceBetResult resumed = service.placeBet(command);

        assertEquals(TicketStatus.PENDING, resumed.status());
        BetPlacementSaga resumedSaga = sagaRepository.sagasByRequest.get(command.requestId());
        assertEquals(BetPlacementSagaStatus.DEBIT_REQUESTED, resumedSaga.status());
        assertEquals(2, eventGateway.walletDebitRequestedPublishAttempts);
    }

    @Test
    void retriesPoolRegistrationWhenFirstPostDebitAttemptFailed() {
        PlaceBetCommand command = sampleCommand();
        eventGateway.failNextPoolRegistrationPublish = true;
        assertThrows(RuntimeException.class, () -> service.placeBet(command));
        BetPlacementSaga midSaga = sagaRepository.sagasByRequest.get(command.requestId());
        assertEquals(BetPlacementSagaStatus.DEBIT_REQUESTED, midSaga.status());

        service.placeBet(command);
        assertEquals(0, eventGateway.poolRegisterRequestedEvents.size());
        BetPlacementSaga updated = sagaRepository.sagasByRequest.get(command.requestId());
        assertEquals(BetPlacementSagaStatus.DEBIT_REQUESTED, updated.status());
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

        assertEquals(TicketStatus.PENDING, result.status());
        assertEquals(1, localEventGateway.poolRegisterRequestedEvents.size());
        assertEquals(1, localEventGateway.betPlacedEvents.size());
        assertTrue(localEventGateway.rollBetPlacedEvents.isEmpty());
        assertEquals(BetPlacementSagaStatus.POOL_REQUESTED,
                localSagaRepository.sagasByRequest.get(command.requestId()).status());
    }

    @Test
    void placeBetPublishesRollBetPlacedForRollWinBets() {
        PlaceBetCommand command = rollWinCommand();

        PlaceBetResult result = service.placeBet(command);

        assertEquals(TicketStatus.PENDING, result.status());
        assertEquals(1, eventGateway.rollBetPlacedEvents.size());
        assertEquals(1, eventGateway.poolRegisterRequestedEvents.size());
        EventEnvelope<Map<String, Object>> rollBetEnvelope = eventGateway.rollBetPlacedEvents.getFirst();
        EventEnvelope<PoolRegistrationRequestedData> poolRegistrationEnvelope = eventGateway.poolRegisterRequestedEvents.getFirst();
        assertEquals("roll-bet.placed.v1", rollBetEnvelope.eventType());
        assertEquals("corr-roll", rollBetEnvelope.correlationId());
        assertNotNull(rollBetEnvelope.payload().get("rollBetId"));
        assertEquals(rollBetEnvelope.payload().get("rollBetId"), poolRegistrationEnvelope.correlationId());
        assertEquals("bet-roll-1", rollBetEnvelope.payload().get("betId"));
        assertEquals(3, rollBetEnvelope.payload().get("totalLegs"));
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

        assertEquals(1, eventGateway.poolRegisterRequestedEvents.size());
        assertEquals(1, eventGateway.betPlacedEvents.size());

        BetPlacementSaga updated = sagaRepository.sagasByRequest.get(command.requestId());
        assertEquals(BetPlacementSagaStatus.POOL_REQUESTED, updated.status());
        assertTrue(ticketRepository.ticketsById.isEmpty());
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
        assertNotNull(ticket);
        assertEquals(TicketStatus.ACCEPTED, ticket.status());
        assertEquals(1, ticket.acceptedCount());
        assertEquals(1, eventGateway.ticketUpdatedEvents.size());
        assertEquals(1, eventGateway.ticketIssuedEvents.size());
        TicketUpdatedData payload = eventGateway.ticketUpdatedEvents.get(0).payload();
        assertEquals(ticket.ticketId(), payload.ticketId());
        assertEquals("ACCEPTED", payload.status());

        BetPlacementSaga completed = sagaRepository.sagasByRequest.get(command.requestId());
        assertEquals(BetPlacementSagaStatus.COMPLETED, completed.status());
    }

    @Test
    void placeBetFailsWhenPoolClosed() {
        poolAvailabilityService.addStatus("pool-1", false);
        PlaceBetCommand command = sampleCommand();

        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () -> service.placeBet(command));
    }

    @Test
    void placeBetRejectsInvalidBetInputBeforeWalletDebitDispatch() {
        PlaceBetCommand invalid = invalidStakeCommand();

        assertThrows(IllegalArgumentException.class, () -> service.placeBet(invalid));
        assertTrue(eventGateway.betRequestedEvents.isEmpty());
        assertEquals(0, eventGateway.walletDebitRequestedPublishAttempts);
        assertTrue(sagaRepository.sagasByRequest.isEmpty());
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

        assertEquals(1, eventGateway.walletRefundRequestedEvents.size());
        assertEquals("refund:%s:%s".formatted(saga.ticketId(), saga.betDescriptors().get(0).betId()),
                eventGateway.walletRefundRequestedEvents.get(0).payload().referenceId());
        assertEquals(TicketStatus.REJECTED, ticketRepository.ticketsById.get(pending.ticketId()).status());
        BetPlacementSaga updated = sagaRepository.sagasByRequest.get(command.requestId());
        assertEquals(BetPlacementSagaStatus.DEBIT_FAILED, updated.status());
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
        assertEquals(TicketStatus.REJECTED, updatedTicket.status());
        assertEquals(1, eventGateway.ticketUpdatedEvents.size());
        TicketUpdatedData payload = eventGateway.ticketUpdatedEvents.get(0).payload();
        assertEquals(saga.ticketId(), payload.ticketId());
        assertEquals("REJECTED", payload.status());
        assertEquals(BigDecimal.valueOf(5), payload.refundAmount());
        assertEquals("HKD", payload.currency());
    }

    @Test
    void requestTimeoutRefundMarksFailedAndPublishesRefund() {
        PlaceBetCommand command = sampleCommand();
        service.placeBet(command);
        BetPlacementSaga saga = sagaRepository.sagasByRequest.get(command.requestId());

        boolean requested = service.requestTimeoutRefund(saga, NOW.plusSeconds(20), "POOL_REQUEST_TIMEOUT");

        assertTrue(requested);
        assertEquals(1, eventGateway.walletRefundRequestedEvents.size());
        BetPlacementSaga updated = sagaRepository.sagasByRequest.get(command.requestId());
        assertEquals(BetPlacementSagaStatus.DEBIT_FAILED, updated.status());
        assertEquals("POOL_REQUEST_TIMEOUT", updated.failureReason());
        WageringTicket ticket = ticketRepository.ticketsById.get(command.ticketId());
        assertNotNull(ticket);
        assertEquals(TicketStatus.REJECTED, ticket.status());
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

        assertTrue(ULID_PATTERN.matcher(result.ticketId()).matches(), "ticketId should be ULID");
        assertTrue(ULID_PATTERN.matcher(result.correlationId()).matches(), "requestId/correlationId should be ULID");
        assertNotNull(saga);
        assertTrue(ULID_PATTERN.matcher(saga.requestId()).matches(), "requestId should be ULID");
        assertTrue(ULID_PATTERN.matcher(saga.betDescriptors().getFirst().betId()).matches(), "betId should be ULID");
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

        assertEquals(command.ticketId(), result.ticketId());
        assertEquals(command.correlationId(), result.correlationId());
        assertNotNull(saga);
        assertEquals("bet-1", saga.betDescriptors().getFirst().betId());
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

        assertEquals("ulid-test-2", result.ticketId());
        BetPlacementSaga saga = localSagaRepository.sagasByTicket.get(result.ticketId());
        assertNotNull(saga);
        assertEquals("ulid-test-1", saga.requestId());
        assertEquals("ulid-test-3", saga.betDescriptors().getFirst().betId());
        assertEquals("ulid-test-1", saga.correlationId());
    }

    private PlaceBetCommand sampleCommand() {
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                1,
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
                null,
                null,
                "acct-1",
                "ONLINE",
                "HKD",
                List.of(entry)
        );
    }

    private PlaceBetCommand invalidStakeCommand() {
        BetSelectionCommand selection = new BetSelectionCommand(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                1,
                Map.of()
        );
        BetEntryCommand entry = new BetEntryCommand(
                "bet-invalid",
                "pool-1",
                BigDecimal.ONE,
                BigDecimal.valueOf(5),
                1,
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
