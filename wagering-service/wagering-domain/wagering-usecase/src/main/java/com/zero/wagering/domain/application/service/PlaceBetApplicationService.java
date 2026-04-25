package com.zero.wagering.domain.application.service;

import com.zero.common.application.identity.IdentifierCompat;
import com.zero.common.domain.BetTypeRegistry;
import com.zero.common.domain.BetTypeRules;
import com.zero.common.domain.YamlBetTypeRegistry;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import com.zero.common.domain.events.ticket.TicketUpdatedData;
import com.zero.common.domain.bets.Bet;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.wagering.domain.core.BetDescriptor;
import com.zero.wagering.domain.core.BetPlacementRequest;
import com.zero.wagering.domain.core.BetPlacementService;
import com.zero.wagering.domain.core.BetSelectionDescriptor;
import com.zero.wagering.domain.core.DefaultBetPlacementService;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Application-layer orchestration for placing bets.
 */
public class PlaceBetApplicationService {

    private static final String EVENT_TYPE_BET_PLACED = "betting.bet.placed.v1";
    private static final String EVENT_TYPE_ROLL_BET_PLACED = "roll-bet.placed.v1";
    private static final String EVENT_TYPE_POOL_REGISTER_REQUESTED = "pool.register.requested.v1";
    private static final String EVENT_TYPE_WALLET_DEBIT_REQUESTED = "account.wallet.debit-requested.v1";
    private static final String EVENT_TYPE_TICKET_ISSUED = "wagering.ticket-issued.v1";
    private static final String EVENT_TYPE_TICKET_UPDATED = "wagering.ticket.updated.v1";
    private static final String EVENT_VERSION = "v1";
    private static final String EVENT_SOURCE = "wagering-service";
    private final BetPlacementService placementService;
    private final TicketRepository ticketRepository;
    private final BetPlacementSagaRepository sagaRepository;
    private final WageringEventGateway eventGateway;
    private final PoolAvailabilityService poolAvailabilityService;
    private final IdempotencyRecordRepository idempotencyRepository;
    private final Clock clock;
    private final Duration idempotencyTtl;
    private final Supplier<String> idGenerator;
    private final BetTypeRegistry betTypeRegistry;
    private final BetCombinationCalculator betCombinationCalculator;
    private static final Map<BetPoolType, String> RULE_CODE_LOOKUP = createRuleCodeLookup();

    public PlaceBetApplicationService(BetPlacementService placementService,
                                      TicketRepository ticketRepository,
                                      BetPlacementSagaRepository sagaRepository,
                                      WageringEventGateway eventGateway,
                                      PoolAvailabilityService poolAvailabilityService,
                                      Clock clock,
                                      IdempotencyRecordRepository idempotencyRepository,
                                      Duration idempotencyTtl) {
        this(placementService,
                ticketRepository,
                sagaRepository,
                eventGateway,
                poolAvailabilityService,
                clock,
                idempotencyRepository,
                idempotencyTtl,
                OpaqueIdGenerator.uuid());
    }

    public PlaceBetApplicationService(BetPlacementService placementService,
                                      TicketRepository ticketRepository,
                                      BetPlacementSagaRepository sagaRepository,
                                      WageringEventGateway eventGateway,
                                      PoolAvailabilityService poolAvailabilityService,
                                      Clock clock,
                                      IdempotencyRecordRepository idempotencyRepository,
                                      Duration idempotencyTtl,
                                      Supplier<String> idGenerator) {
        this(placementService,
                ticketRepository,
                sagaRepository,
                eventGateway,
                poolAvailabilityService,
                clock,
                idempotencyRepository,
                idempotencyTtl,
                idGenerator,
                createDefaultRegistry(),
                new BetCombinationCalculator());
    }

    public PlaceBetApplicationService(BetPlacementService placementService,
                                      TicketRepository ticketRepository,
                                      BetPlacementSagaRepository sagaRepository,
                                      WageringEventGateway eventGateway,
                                      PoolAvailabilityService poolAvailabilityService,
                                      Clock clock,
                                      IdempotencyRecordRepository idempotencyRepository,
                                      Duration idempotencyTtl,
                                      Supplier<String> idGenerator,
                                      BetTypeRegistry betTypeRegistry,
                                      BetCombinationCalculator betCombinationCalculator) {
        this.placementService = placementService;
        this.ticketRepository = ticketRepository;
        this.sagaRepository = sagaRepository;
        this.eventGateway = eventGateway;
        this.poolAvailabilityService = poolAvailabilityService;
        this.idempotencyRepository = idempotencyRepository;
        this.clock = clock;
        this.idempotencyTtl = idempotencyTtl;
        this.idGenerator = idGenerator == null ? OpaqueIdGenerator.uuid() : idGenerator;
        this.betTypeRegistry = Objects.requireNonNull(betTypeRegistry, "betTypeRegistry");
        this.betCombinationCalculator = Objects.requireNonNull(betCombinationCalculator, "betCombinationCalculator");
    }

    public PlaceBetApplicationService(BetPlacementService placementService,
                                      TicketRepository ticketRepository,
                                      BetPlacementSagaRepository sagaRepository,
                                      WageringEventGateway eventGateway,
                                      Clock clock) {
        this(placementService,
                ticketRepository,
                sagaRepository,
                eventGateway,
                PoolAvailabilityService.alwaysOpen(),
                clock,
                NoopIdempotencyRecordRepository.INSTANCE,
                Duration.ZERO);
    }

    public PlaceBetApplicationService(TicketRepository ticketRepository,
                                      BetPlacementSagaRepository sagaRepository,
                                      WageringEventGateway eventGateway) {
        this(new DefaultBetPlacementService(),
                ticketRepository,
                sagaRepository,
                eventGateway,
                PoolAvailabilityService.alwaysOpen(),
                Clock.systemUTC(),
                NoopIdempotencyRecordRepository.INSTANCE,
                Duration.ZERO);
    }

    public PlaceBetResult placeBet(PlaceBetCommand command) {
        String requestId = resolveRequestId(command);
        Instant now = clock.instant();

        Optional<PlaceBetResult> completedTicket = ticketRepository.findByRequestId(requestId)
                .map(this::toResult);
        if (completedTicket.isPresent()) {
            return completedTicket.get();
        }

        Optional<PlaceBetResult> idempotentResult = findResultFromIdempotency(requestId, command.accountId());
        if (idempotentResult.isPresent()) {
            return idempotentResult.get();
        }

        Optional<BetPlacementSaga> existingSaga = sagaRepository.findByRequestId(requestId);
        if (existingSaga.isPresent()) {
            return resumeSaga(existingSaga.get(), now);
        }

        ensurePoolsAcceptBets(command.bets());

        boolean reserved = idempotencyRepository.reserve(requestId, command.accountId(), now.plus(idempotencyTtl));
        if (!reserved) {
            return findResultFromIdempotency(requestId, command.accountId())
                    .or(() -> sagaRepository.findByRequestId(requestId).map(saga -> resumeSaga(saga, now)))
                    .orElseGet(() -> new PlaceBetResult(
                            command.ticketId(),
                            requestId,
                            now,
                            TicketStatus.PENDING,
                            0,
                            0,
                            List.of()
                    ));
        }

        String ticketId = command.ticketId() != null ? command.ticketId() : idGenerator.get();
        String correlationId = resolveCorrelationId(command, ticketId, requestId);
        List<BetDescriptor> descriptors = mapDescriptors(command.bets());
        ensureAllBetsArePlaceable(ticketId, requestId, correlationId, command, descriptors);
        BigDecimal totalStake = descriptors.stream()
                .map(BetDescriptor::totalStake)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BetPlacementSaga saga = new BetPlacementSaga(
                requestId,
                ticketId,
                correlationId,
                command.accountId(),
                command.accountId(),
                command.channel(),
                command.currency(),
                descriptors,
                BetPlacementSagaStatus.PENDING_DEBIT,
                totalStake,
                now,
                now,
                null,
                null
        );
        sagaRepository.save(saga);

        BetPlacementSaga debitRequestedSaga = dispatchWalletDebitRequestAndMarkRequested(saga, now);
        publishPoolAndBetPlaced(debitRequestedSaga, now);
        sagaRepository.save(debitRequestedSaga.withStatus(BetPlacementSagaStatus.POOL_REQUESTED, now));

        PlaceBetResult result = new PlaceBetResult(
                ticketId,
                correlationId,
                now,
                TicketStatus.PENDING,
                0,
                0,
                List.of()
        );

        return result;
    }

    private void ensurePoolsAcceptBets(List<BetEntryCommand> betCommands) {
        for (BetEntryCommand bet : betCommands) {
            PoolAvailabilityStatus status = poolAvailabilityService.getAvailability(bet.poolId());
            if (status != null && !status.acceptingBets()) {
                throw new IllegalStateException("Pool %s is not accepting bets".formatted(bet.poolId()));
            }
        }
    }

    private PlaceBetResult resumeSaga(BetPlacementSaga saga, Instant now) {
        if (saga.status() == BetPlacementSagaStatus.COMPLETED) {
            return ticketRepository.findByTicketId(saga.ticketId())
                    .map(this::toResult)
                    .orElseGet(() -> pendingResult(saga));
        }
        if (saga.status() == BetPlacementSagaStatus.DEBIT_FAILED) {
            return new PlaceBetResult(
                    saga.ticketId(),
                    saga.correlationId(),
                    saga.updatedAt(),
                    TicketStatus.REJECTED,
                    0,
                    saga.betDescriptors().size(),
                    List.of()
            );
        }
        if (saga.status() == BetPlacementSagaStatus.PENDING_DEBIT) {
            dispatchWalletDebitRequestAndMarkRequested(saga, now);
        }
        return pendingResult(saga);
    }

    public void completeBetAfterWalletDebit(BetPlacementSaga saga, WalletDebitedData walletDebited, Instant occurredAt) {
        if (saga.status() == BetPlacementSagaStatus.POOL_REQUESTED
                || saga.status() == BetPlacementSagaStatus.REFUND_REQUESTED
                || saga.status() == BetPlacementSagaStatus.DEBIT_FAILED
                || saga.status() == BetPlacementSagaStatus.COMPLETED) {
            return;
        }

        BetPlacementRequest placementRequest = new BetPlacementRequest(
                saga.ticketId(),
                saga.requestId(),
                saga.correlationId(),
                saga.accountId(),
                saga.channel(),
                saga.currency(),
                saga.betDescriptors()
        );

        BetPlacementSaga confirmedSaga = saga.status() == BetPlacementSagaStatus.DEBIT_CONFIRMED
                ? saga
                : saga.markDebitConfirmed(walletDebited.walletId(), occurredAt);
        if (saga.status() != BetPlacementSagaStatus.DEBIT_CONFIRMED) {
            sagaRepository.save(confirmedSaga);
        }

        var result = placementService.placeTicket(placementRequest);
        if (result.acceptedBets().isEmpty()) {
            BetPlacementSaga refundSaga = confirmedSaga.markRefundRequested("INVALID_BET_INPUT", occurredAt);
            sagaRepository.save(refundSaga);
            publishWalletRefundRequested(refundSaga, null, refundSaga.totalStake(), "INVALID_BET_INPUT", occurredAt);
            markBetFailed(refundSaga, occurredAt, "INVALID_BET_INPUT");
            return;
        }

        result.acceptedBets().forEach(bet -> {
            publishPoolRegisterRequested(confirmedSaga, bet, occurredAt);
            publishBetPlaced(
                    confirmedSaga.ticketId(),
                    confirmedSaga.correlationId(),
                    bet,
                    occurredAt,
                    confirmedSaga.channel(),
                    confirmedSaga.currency()
            );
        });

        BetPlacementSaga poolRequested = confirmedSaga.withStatus(BetPlacementSagaStatus.POOL_REQUESTED, occurredAt);
        sagaRepository.save(poolRequested);
    }

    public void handlePoolRegisterAccepted(BetRegisteredData betRegistered, Instant occurredAt) {
        if (betRegistered.ticketId() == null || betRegistered.ticketId().isBlank()) {
            return;
        }
        Optional<BetPlacementSaga> sagaOpt = sagaRepository.findByTicketId(betRegistered.ticketId());
        if (sagaOpt.isEmpty()) {
            return;
        }
        BetPlacementSaga saga = sagaOpt.get();
        if (saga.status() == BetPlacementSagaStatus.COMPLETED) {
            return;
        }

        BetPlacementRequest placementRequest = new BetPlacementRequest(
                saga.ticketId(),
                saga.requestId(),
                saga.correlationId(),
                saga.accountId(),
                saga.channel(),
                saga.currency(),
                saga.betDescriptors()
        );

        var result = placementService.placeTicket(placementRequest);
        int acceptedCount = result.acceptedBets().size();
        int rejectedCount = Math.max(0, saga.betDescriptors().size() - acceptedCount);
        TicketStatus status = resolveStatus(acceptedCount, rejectedCount);

        WageringTicket ticket = new WageringTicket(
                saga.ticketId(),
                saga.requestId(),
                saga.correlationId(),
                saga.accountId(),
                saga.channel(),
                saga.currency(),
                saga.createdAt(),
                status,
                acceptedCount,
                rejectedCount,
                result.acceptedBets()
        );
        ticketRepository.save(ticket);
        idempotencyRepository.update(saga.requestId(), saga.accountId(), saga.ticketId(), status, occurredAt);

        BetPlacementSaga completed = saga.withStatus(BetPlacementSagaStatus.COMPLETED, occurredAt);
        sagaRepository.save(completed);

        TicketUpdatedData payload = new TicketUpdatedData(
                ticket.ticketId(),
                ticket.accountId(),
                ticket.status().name(),
                null,
                ticket.currency(),
                occurredAt,
                null
        );
        EventEnvelope<TicketUpdatedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_TICKET_UPDATED,
                EVENT_VERSION,
                occurredAt,
                saga.correlationId(),
                EVENT_SOURCE,
                payload
        );
        eventGateway.publishTicketUpdated(envelope);
        if (!result.acceptedBets().isEmpty()) {
            publishTicketIssued(ticket, result.acceptedBets(), saga.correlationId(), occurredAt);
        }
    }

    public void handlePoolRegisterRejected(BetRejectedData betRejected, Instant occurredAt) {
        if (betRejected.ticketId() == null || betRejected.ticketId().isBlank()) {
            return;
        }
        Optional<BetPlacementSaga> sagaOpt = sagaRepository.findByTicketId(betRejected.ticketId());
        if (sagaOpt.isEmpty()) {
            return;
        }
        BetPlacementSaga saga = sagaOpt.get();
        if (saga.status() == BetPlacementSagaStatus.DEBIT_FAILED) {
            return;
        }
        BetPlacementSaga refundSaga = saga.markRefundRequested(betRejected.reason().name(), occurredAt);
        sagaRepository.save(refundSaga);

        BigDecimal refundAmount = resolveRefundAmount(refundSaga, betRejected.betId());
        publishWalletRefundRequested(refundSaga, betRejected.betId(), refundAmount, betRejected.reason().name(), occurredAt);

        markBetFailed(refundSaga, occurredAt, betRejected.reason().name());
    }

    public boolean requestTimeoutRefund(BetPlacementSaga saga, Instant occurredAt, String reason) {
        if (saga == null || saga.status() != BetPlacementSagaStatus.POOL_REQUESTED) {
            return false;
        }
        BetPlacementSaga latest = sagaRepository.findByRequestId(saga.requestId()).orElse(saga);
        if (latest.status() != BetPlacementSagaStatus.POOL_REQUESTED) {
            return false;
        }
        String resolvedReason = reason == null || reason.isBlank() ? "POOL_REQUEST_TIMEOUT" : reason;
        BetPlacementSaga refundSaga = latest.markRefundRequested(resolvedReason, occurredAt);
        sagaRepository.save(refundSaga);
        publishWalletRefundRequested(refundSaga, null, refundSaga.totalStake(), resolvedReason, occurredAt);
        markBetFailed(refundSaga, occurredAt, resolvedReason);
        return true;
    }

    public void markBetFailed(BetPlacementSaga saga, Instant occurredAt, String reason) {
        BetPlacementSaga failed = saga.markFailure(reason, occurredAt);
        sagaRepository.save(failed);

        WageringTicket ticket = buildRejectedTicket(
                saga,
                ticketRepository.findByTicketId(saga.ticketId()).orElse(null),
                occurredAt
        );
        ticketRepository.save(ticket);
        idempotencyRepository.update(saga.requestId(), saga.accountId(), saga.ticketId(), TicketStatus.REJECTED, occurredAt);
    }

    public void finalizeAfterWalletRefund(BetPlacementSaga saga,
                                          WalletRefundedData walletRefunded,
                                          Instant occurredAt) {
        BetPlacementSaga completed = saga.withStatus(BetPlacementSagaStatus.COMPLETED, occurredAt);
        sagaRepository.save(completed);

        WageringTicket ticket = buildRejectedTicket(
                saga,
                ticketRepository.findByTicketId(saga.ticketId()).orElse(null),
                occurredAt
        );
        ticketRepository.save(ticket);
        idempotencyRepository.update(saga.requestId(), saga.accountId(), saga.ticketId(), TicketStatus.REJECTED, occurredAt);

        TicketUpdatedData payload = new TicketUpdatedData(
                ticket.ticketId(),
                ticket.accountId(),
                ticket.status().name(),
                walletRefunded.amount(),
                ticket.currency(),
                occurredAt,
                walletRefunded.reasonCode() != null ? walletRefunded.reasonCode() : saga.failureReason()
        );
        EventEnvelope<TicketUpdatedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_TICKET_UPDATED,
                EVENT_VERSION,
                occurredAt,
                saga.correlationId(),
                EVENT_SOURCE,
                payload
        );
        eventGateway.publishTicketUpdated(envelope);
    }

    private List<BetDescriptor> mapDescriptors(List<BetEntryCommand> betCommands) {
        return betCommands.stream()
                .map(this::mapDescriptor)
                .collect(Collectors.toList());
    }

    private BetDescriptor mapDescriptor(BetEntryCommand command) {
        BetSelectionCommand selection = command.selection();
        String betId = command.betId() != null && !command.betId().isBlank()
                ? command.betId()
                : idGenerator.get();
        int combinationsCount = betCombinationCalculator.calculate(selection);
        if (combinationsCount < 1) {
            combinationsCount = 1;
        }
        BigDecimal baseStake = resolveBaseStake(selection.poolType());
        BigDecimal totalStake = baseStake
                .multiply(command.betUnit())
                .multiply(BigDecimal.valueOf(combinationsCount));
        BetSelectionDescriptor selectionDescriptor = new BetSelectionDescriptor(
                selection.poolType(),
                selection.selectionFormat(),
                selection.placeMasks(),
                selection.lineCount() != null ? selection.lineCount() : combinationsCount,
                selection.metadata()
        );

        return new BetDescriptor(
                betId,
                command.poolId(),
                command.betUnit(),
                baseStake,
                combinationsCount,
                totalStake,
                selectionDescriptor
        );
    }

    private BigDecimal resolveBaseStake(BetPoolType poolType) {
        return betTypeRegistry.findRulesByCode(resolveRuleCode(poolType))
                .flatMap(BetTypeRules::unitPrice)
                .filter(unitPrice -> unitPrice.signum() > 0)
                .orElseThrow(() -> new IllegalArgumentException("unitPrice missing for poolType " + poolType));
    }

    private static String resolveRuleCode(BetPoolType poolType) {
        return RULE_CODE_LOOKUP.getOrDefault(poolType, poolType.name());
    }

    private PlaceBetResult toResult(WageringTicket ticket) {
        return new PlaceBetResult(
                ticket.ticketId(),
                ticket.correlationId(),
                ticket.createdAt(),
                ticket.status(),
                ticket.acceptedCount(),
                ticket.rejectedCount(),
                ticket.acceptedBets()
        );
    }

    private TicketStatus resolveStatus(int acceptedCount, int rejectedCount) {
        if (acceptedCount == 0) {
            return TicketStatus.REJECTED;
        }
        if (rejectedCount == 0) {
            return TicketStatus.ACCEPTED;
        }
        return TicketStatus.PARTIALLY_ACCEPTED;
    }

    private String resolveCorrelationId(PlaceBetCommand command, String ticketId, String requestId) {
        if (command.correlationId() != null && !command.correlationId().isBlank()) {
            return command.correlationId();
        }
        if (requestId != null && !requestId.isBlank()) {
            return requestId;
        }
        return ticketId;
    }

    private String resolveRequestId(PlaceBetCommand command) {
        if (command.requestId() != null && !command.requestId().isBlank()) {
            return command.requestId();
        }
        return idGenerator.get();
    }

    private PlaceBetResult pendingResult(BetPlacementSaga saga) {
        return new PlaceBetResult(
                saga.ticketId(),
                saga.correlationId(),
                saga.updatedAt(),
                TicketStatus.PENDING,
                0,
                0,
                List.of()
        );
    }

    private BetPlacementSaga dispatchWalletDebitRequestAndMarkRequested(BetPlacementSaga saga, Instant at) {
        publishWalletDebitRequested(saga, at);
        BetPlacementSaga debitRequested = saga.withStatus(BetPlacementSagaStatus.DEBIT_REQUESTED, at);
        sagaRepository.save(debitRequested);
        idempotencyRepository.update(saga.requestId(), saga.accountId(), saga.ticketId(), TicketStatus.PENDING, at);
        return debitRequested;
    }

    private void publishPoolAndBetPlaced(BetPlacementSaga saga, Instant occurredAt) {
        BetPlacementRequest placementRequest = new BetPlacementRequest(
                saga.ticketId(),
                saga.requestId(),
                saga.correlationId(),
                saga.accountId(),
                saga.channel(),
                saga.currency(),
                saga.betDescriptors()
        );
        var result = placementService.placeTicket(placementRequest);
        List<Bet> betsToPublish = result.acceptedBets().isEmpty()
                ? saga.betDescriptors().stream()
                .map(descriptor -> new Bet(
                        descriptor.betId(),
                        saga.accountId(),
                        descriptor.poolId(),
                        List.of(new com.zero.common.domain.BetSelection(
                                descriptor.selection().poolType(),
                                descriptor.selection().selectionFormat(),
                                descriptor.selection().placeMasks(),
                                descriptor.selection().lineCount(),
                                descriptor.selection().metadata()
                        )),
                        descriptor.betUnit(),
                        descriptor.baseStake(),
                        descriptor.combinationsCount(),
                        descriptor.totalStake(),
                        com.zero.common.domain.bets.BetStatus.ACCEPTED,
                        occurredAt
                ))
                .toList()
                : result.acceptedBets();

        betsToPublish.forEach(bet -> {
            publishPoolRegisterRequested(saga, bet, occurredAt);
            publishBetPlaced(
                    saga.ticketId(),
                    saga.correlationId(),
                    bet,
                    occurredAt,
                    saga.channel(),
                    saga.currency()
            );
            if (isRollBet(bet)) {
                publishRollBetPlaced(saga, bet, occurredAt);
            }
        });
    }

    private void ensureAllBetsArePlaceable(String ticketId,
                                           String requestId,
                                           String correlationId,
                                           PlaceBetCommand command,
                                           List<BetDescriptor> descriptors) {
        BetPlacementRequest request = new BetPlacementRequest(
                ticketId,
                requestId,
                correlationId,
                command.accountId(),
                command.channel(),
                command.currency(),
                descriptors
        );
        if (placementService.placeTicket(request).acceptedBets().size() != descriptors.size()) {
            throw new IllegalArgumentException("invalid bet input: request contains non-placeable bet entries");
        }
    }

    private void publishWalletDebitRequested(BetPlacementSaga saga, Instant now) {
        WalletDebitRequestedData payload = new WalletDebitRequestedData(
                saga.requestId(),
                saga.walletId(),
                saga.accountId(),
                saga.totalStake(),
                saga.currency(),
                saga.ticketId(),
                "BET_STAKE",
                now,
                saga.correlationId()
        );
        EventEnvelope<WalletDebitRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_WALLET_DEBIT_REQUESTED,
                EVENT_VERSION,
                now,
                saga.correlationId(),
                EVENT_SOURCE,
                payload
        );
        eventGateway.publishWalletDebitRequested(envelope);
    }

    private void publishWalletRefundRequested(BetPlacementSaga saga,
                                              String betId,
                                              BigDecimal amount,
                                              String reason,
                                              Instant requestedAt) {
        WalletRefundRequestedData payload = new WalletRefundRequestedData(
                UUID.randomUUID().toString(),
                saga.walletId(),
                saga.accountId(),
                amount,
                saga.currency(),
                buildRefundReferenceId(saga.ticketId(), betId),
                reason,
                requestedAt,
                saga.correlationId()
        );
        EventEnvelope<WalletRefundRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.refund-requested.v1",
                EVENT_VERSION,
                requestedAt,
                saga.correlationId(),
                EVENT_SOURCE,
                payload
        );
        eventGateway.publishWalletRefundRequested(envelope);
    }

    private String buildRefundReferenceId(String ticketId, String betId) {
        if (betId == null || betId.isBlank()) {
            return "refund:%s".formatted(ticketId);
        }
        return "refund:%s:%s".formatted(ticketId, betId);
    }

    private BigDecimal resolveRefundAmount(BetPlacementSaga saga, String betId) {
        return saga.betDescriptors().stream()
                .filter(descriptor -> descriptor.betId().equals(betId))
                .map(BetDescriptor::totalStake)
                .findFirst()
                .orElse(saga.totalStake());
    }

    private void publishBetPlaced(String ticketId,
                                  String correlationId,
                                  Bet bet,
                                  Instant occurredAt,
                                  String channel,
                                  String currency) {
        BetPlacedData payload = new BetPlacedData(
                ticketId,
                bet.betId(),
                bet.accountId(),
                bet.poolId(),
                bet.selections().isEmpty() ? null : bet.selections().get(0),
                bet.totalStake(),
                currency,
                channel,
                bet.status().name(),
                occurredAt
        );

        EventEnvelope<BetPlacedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_BET_PLACED,
                EVENT_VERSION,
                occurredAt,
                correlationId,
                EVENT_SOURCE,
                payload
        );

        eventGateway.publishBetPlaced(envelope);
    }

    private void publishRollBetPlaced(BetPlacementSaga saga, Bet bet, Instant occurredAt) {
        BetSelectionDescriptor selection = saga.betDescriptors().stream()
                .filter(descriptor -> descriptor.betId().equals(bet.betId()))
                .map(BetDescriptor::selection)
                .findFirst()
                .orElse(null);
        if (selection == null) {
            return;
        }

        int totalLegs = resolveTotalLegs(selection);
        UUID rollBetId = resolveRollBetId(selection.metadata(), saga.correlationId(), bet.betId());
        Map<Integer, String> legPools = resolveRollLegPools(selection.metadata(), bet.poolId(), totalLegs);
        Map<String, Object> payload = new HashMap<>();
        payload.put("rollBetId", rollBetId.toString());
        payload.put("betId", bet.betId());
        payload.put("accountId", bet.accountId());
        payload.put("channel", saga.channel());
        payload.put("currency", saga.currency());
        payload.put("selectionFormat", selection.selectionFormat().name());
        payload.put("placeMasks", selection.placeMasks());
        payload.put("lineCount", selection.lineCount());
        payload.put("totalLegs", totalLegs);
        payload.put("legs", IntStream.rangeClosed(1, totalLegs)
                .mapToObj(leg -> Map.<String, Object>of(
                        "legNumber", leg,
                        "poolId", legPools.getOrDefault(leg, bet.poolId())
                ))
                .toList());
        payload.put("initialStake", money(bet.totalStake(), saga.currency()));
        EventEnvelope<Map<String, Object>> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_ROLL_BET_PLACED,
                EVENT_VERSION,
                occurredAt,
                saga.correlationId(),
                EVENT_SOURCE,
                payload
        );
        eventGateway.publishRollBetPlaced(envelope);
    }

    private boolean isRollBet(Bet bet) {
        return !bet.selections().isEmpty() && bet.selections().getFirst().poolType() == BetPoolType.ROLL_WIN;
    }

    private int resolveTotalLegs(BetSelectionDescriptor selection) {
        Integer fromLineCount = selection.lineCount();
        int fromMasks = selection.placeMasks() == null ? 0 : selection.placeMasks().size();
        Integer fromMetadata = parsePositiveInt(selection.metadata(), "totalLegs", "total_legs");
        int resolved = fromMetadata != null
                ? fromMetadata
                : (fromLineCount != null && fromLineCount > 0 ? fromLineCount : fromMasks);
        return Math.max(1, resolved);
    }

    private UUID resolveRollBetId(Map<String, String> metadata, String correlationId, String betId) {
        if (metadata != null) {
            String explicit = firstNonBlank(metadata.get("rollBetId"), metadata.get("roll_bet_id"));
            if (explicit != null) {
                return IdentifierCompat.parse("rollBetId", explicit);
            }
        }
        String seed = firstNonBlank(correlationId, betId, UUID.randomUUID().toString());
        return IdentifierCompat.fallback("rollBetId", seed);
    }

    private Integer parsePositiveInt(Map<String, String> metadata, String... keys) {
        if (metadata == null) {
            return null;
        }
        for (String key : keys) {
            String value = metadata.get(key);
            if (value == null || value.isBlank()) {
                continue;
            }
            try {
                int parsed = Integer.parseInt(value);
                if (parsed > 0) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {
                // Skip malformed values and continue fallback resolution.
            }
        }
        return null;
    }

    private Map<Integer, String> resolveRollLegPools(Map<String, String> metadata, String firstPoolId, int totalLegs) {
        Map<Integer, String> pools = new HashMap<>();
        pools.put(1, firstPoolId);
        for (int leg = 2; leg <= totalLegs; leg++) {
            String keyA = "leg" + leg + "PoolId";
            String keyB = "leg_" + leg + "_pool_id";
            String poolId = metadata == null ? null : firstNonBlank(metadata.get(keyA), metadata.get(keyB));
            pools.put(leg, poolId == null ? firstPoolId : poolId);
        }
        return pools;
    }

    private String firstNonBlank(String... candidates) {
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank()) {
                return candidate;
            }
        }
        return null;
    }

    private Map<String, Object> money(BigDecimal amount, String currency) {
        BigDecimal safeAmount = amount == null ? BigDecimal.ZERO : amount.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal[] unitsAndFraction = safeAmount.divideAndRemainder(BigDecimal.ONE);
        return Map.of(
                "units", unitsAndFraction[0].longValue(),
                "nanos", unitsAndFraction[1].movePointRight(9).intValue(),
                "currencyCode", (currency == null || currency.isBlank()) ? "SGD" : currency
        );
    }

    private void publishPoolRegisterRequested(BetPlacementSaga saga,
                                              Bet bet,
                                              Instant occurredAt) {
        String eventCorrelationId = resolvePoolRegistrationCorrelationId(saga, bet);
        PoolRegistrationRequestedData payload = new PoolRegistrationRequestedData(
                saga.ticketId(),
                bet.betId(),
                bet.accountId(),
                bet.poolId(),
                null,
                bet.selections().isEmpty() ? null : bet.selections().getFirst().poolType(),
                bet.selections(),
                bet.baseStake(),
                bet.betUnit(),
                bet.combinationsCount(),
                bet.totalStake(),
                saga.channel(),
                saga.currency(),
                occurredAt
        );

        EventEnvelope<PoolRegistrationRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_POOL_REGISTER_REQUESTED,
                EVENT_VERSION,
                occurredAt,
                eventCorrelationId,
                EVENT_SOURCE,
                payload
        );

        eventGateway.publishPoolRegistrationRequested(envelope);
    }

    private String resolvePoolRegistrationCorrelationId(BetPlacementSaga saga, Bet bet) {
        if (!isRollBet(bet) || bet.selections().isEmpty()) {
            return saga.correlationId();
        }
        BetSelectionDescriptor selection = saga.betDescriptors().stream()
                .filter(descriptor -> descriptor.betId().equals(bet.betId()))
                .map(BetDescriptor::selection)
                .findFirst()
                .orElse(null);
        if (selection == null) {
            return saga.correlationId();
        }
        return resolveRollBetId(selection.metadata(), saga.correlationId(), bet.betId()).toString();
    }

    private void publishTicketIssued(WageringTicket ticket,
                                     List<Bet> acceptedBets,
                                     String correlationId,
                                     Instant occurredAt) {
        BigDecimal totalStake = acceptedBets.stream()
                .map(Bet::totalStake)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<TicketIssuedData.TicketBet> betDetails = acceptedBets.stream()
                .map(this::toTicketBet)
                .collect(Collectors.toList());

        TicketIssuedData payload = new TicketIssuedData(
                ticket.ticketId(),
                ticket.accountId(),
                ticket.channel(),
                ticket.currency(),
                totalStake,
                occurredAt,
                ticket.acceptedCount(),
                ticket.rejectedCount(),
                betDetails
        );
        EventEnvelope<TicketIssuedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_TICKET_ISSUED,
                EVENT_VERSION,
                occurredAt,
                correlationId,
                EVENT_SOURCE,
                payload
        );
        eventGateway.publishTicketIssued(envelope);
    }

    private TicketIssuedData.TicketBet toTicketBet(Bet bet) {
        return new TicketIssuedData.TicketBet(
                bet.betId(),
                bet.poolId(),
                bet.selections().get(0).poolType(),
                bet.betUnit(),
                bet.baseStake(),
                bet.combinationsCount(),
                bet.totalStake(),
                bet.selections(),
                bet.createdAt()
        );
    }

    private WageringTicket buildRejectedTicket(BetPlacementSaga saga,
                                               WageringTicket existingTicket,
                                               Instant occurredAt) {
        String requestId = existingTicket != null && existingTicket.requestId() != null
                ? existingTicket.requestId()
                : saga.requestId();
        String correlationId = existingTicket != null && existingTicket.correlationId() != null
                ? existingTicket.correlationId()
                : saga.correlationId();
        String accountId = existingTicket != null && existingTicket.accountId() != null
                ? existingTicket.accountId()
                : saga.accountId();
        String channel = existingTicket != null && existingTicket.channel() != null
                ? existingTicket.channel()
                : saga.channel();
        String currency = existingTicket != null && existingTicket.currency() != null
                ? existingTicket.currency()
                : saga.currency();
        Instant createdAt = existingTicket != null && existingTicket.createdAt() != null
                ? existingTicket.createdAt()
                : occurredAt;

        return new WageringTicket(
                saga.ticketId(),
                requestId,
                correlationId,
                accountId,
                channel,
                currency,
                createdAt,
                TicketStatus.REJECTED,
                0,
                saga.betDescriptors().size(),
                List.of()
        );
    }

    private Optional<PlaceBetResult> findResultFromIdempotency(String requestId, String accountId) {
        return idempotencyRepository.find(requestId, accountId)
                .flatMap(record -> record.ticketId() == null
                        ? Optional.empty()
                        : ticketRepository.findByTicketId(record.ticketId()).map(this::toResult));
    }

    private static Map<BetPoolType, String> createRuleCodeLookup() {
        Map<BetPoolType, String> lookup = new EnumMap<>(BetPoolType.class);
        lookup.put(BetPoolType.ROLL_WIN, "ROLL");
        return lookup;
    }

    private static BetTypeRegistry createDefaultRegistry() {
        YamlBetTypeRegistry registry = new YamlBetTypeRegistry();
        try {
            registry.load("/bet-rules.yaml");
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load bet rules from classpath", e);
        }
        return registry;
    }

    private static final class NoopIdempotencyRecordRepository implements IdempotencyRecordRepository {

        private static final NoopIdempotencyRecordRepository INSTANCE = new NoopIdempotencyRecordRepository();

        @Override
        public boolean reserve(String requestId, String accountId, Instant expiresAt) {
            return true;
        }

        @Override
        public Optional<IdempotencyRecord> find(String requestId, String accountId) {
            return Optional.empty();
        }

        @Override
        public void update(String requestId, String accountId, String ticketId, TicketStatus status, Instant updatedAt) {
            // no-op
        }
    }
}
