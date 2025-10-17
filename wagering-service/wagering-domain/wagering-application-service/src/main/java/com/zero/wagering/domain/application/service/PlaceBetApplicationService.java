package com.zero.wagering.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.wagering.domain.core.BetDescriptor;
import com.zero.wagering.domain.core.BetPlacementRequest;
import com.zero.wagering.domain.core.BetPlacementService;
import com.zero.wagering.domain.core.BetSelectionDescriptor;
import com.zero.wagering.domain.core.DefaultBetPlacementService;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Application-layer orchestration for placing bets.
 */
public class PlaceBetApplicationService {

    private static final String EVENT_TYPE_BET_REQUESTED = "betting.bet.requested.v1";
    private static final String EVENT_TYPE_BET_PLACED = "betting.bet.placed.v1";
    private static final String EVENT_TYPE_WALLET_DEBIT_REQUESTED = "account.wallet.debit-requested.v1";
    private static final String EVENT_VERSION = "v1";
    private static final String EVENT_SOURCE = "wagering-service";
    private final BetPlacementService placementService;
    private final TicketRepository ticketRepository;
    private final BetPlacementSagaRepository sagaRepository;
    private final WageringEventGateway eventGateway;
    private final Clock clock;

    public PlaceBetApplicationService(BetPlacementService placementService,
                                      TicketRepository ticketRepository,
                                      BetPlacementSagaRepository sagaRepository,
                                      WageringEventGateway eventGateway,
                                      Clock clock) {
        this.placementService = placementService;
        this.ticketRepository = ticketRepository;
        this.sagaRepository = sagaRepository;
        this.eventGateway = eventGateway;
        this.clock = clock;
    }

    public PlaceBetApplicationService(TicketRepository ticketRepository,
                                      BetPlacementSagaRepository sagaRepository,
                                      WageringEventGateway eventGateway) {
        this(new DefaultBetPlacementService(), ticketRepository, sagaRepository, eventGateway, Clock.systemUTC());
    }

    public PlaceBetResult placeBet(PlaceBetCommand command) {
        String requestId = resolveRequestId(command);

        Optional<PlaceBetResult> completedTicket = ticketRepository.findByRequestId(requestId)
                .map(this::toResult);
        if (completedTicket.isPresent()) {
            return completedTicket.get();
        }

        Optional<PlaceBetResult> existingSaga = resumeSaga(requestId);
        if (existingSaga.isPresent()) {
            return existingSaga.get();
        }

        String ticketId = command.ticketId() != null ? command.ticketId() : UUID.randomUUID().toString();
        String correlationId = resolveCorrelationId(command, ticketId, requestId);
        Instant now = clock.instant();
        List<BetDescriptor> descriptors = mapDescriptors(command.bets());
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

        descriptors.forEach(descriptor -> publishBetRequested(ticketId, correlationId, command, descriptor, now));

        publishWalletDebitRequested(saga, now);
        sagaRepository.save(saga.withStatus(BetPlacementSagaStatus.DEBIT_REQUESTED, now));

        return new PlaceBetResult(
                ticketId,
                correlationId,
                now,
                TicketStatus.PENDING,
                0,
                0,
                List.of()
        );
    }

    private Optional<PlaceBetResult> resumeSaga(String requestId) {
        return sagaRepository.findByRequestId(requestId)
                .map(saga -> {
                    if (saga.status() == BetPlacementSagaStatus.COMPLETED) {
                        return ticketRepository.findByTicketId(saga.ticketId())
                                .map(this::toResult)
                                .orElseGet(() -> new PlaceBetResult(
                                        saga.ticketId(),
                                        saga.correlationId(),
                                        saga.updatedAt(),
                                        TicketStatus.PENDING,
                                        0,
                                        0,
                                        List.of()
                                ));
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
                    return new PlaceBetResult(
                            saga.ticketId(),
                            saga.correlationId(),
                            saga.updatedAt(),
                            TicketStatus.PENDING,
                            0,
                            0,
                            List.of()
                    );
                });
    }

    public void completeBetAfterWalletDebit(BetPlacementSaga saga, WalletDebitedData walletDebited, Instant occurredAt) {
        if (ticketRepository.findByTicketId(saga.ticketId()).isPresent()) {
            sagaRepository.save(saga.withStatus(BetPlacementSagaStatus.COMPLETED, occurredAt));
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

        BetPlacementSaga confirmedSaga = saga.markDebitConfirmed(walletDebited.walletId(), occurredAt);
        sagaRepository.save(confirmedSaga);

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
                occurredAt,
                status,
                acceptedCount,
                rejectedCount,
                result.acceptedBets()
        );
        ticketRepository.save(ticket);

        result.acceptedBets()
                .forEach(bet -> publishBetPlaced(
                        saga.ticketId(),
                        saga.correlationId(),
                        bet,
                        occurredAt,
                        saga.channel(),
                        saga.currency()
                ));

        sagaRepository.save(confirmedSaga.withStatus(BetPlacementSagaStatus.COMPLETED, occurredAt));
    }

    public void handleBetRejected(BetRejectedData betRejected, Instant occurredAt) {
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
        publishWalletRefundRequested(refundSaga, refundAmount, betRejected.reason().name(), occurredAt);

        markBetFailed(refundSaga, occurredAt, betRejected.reason().name());
    }

    public void markBetFailed(BetPlacementSaga saga, Instant occurredAt, String reason) {
        BetPlacementSaga failed = saga.markFailure(reason, occurredAt);
        sagaRepository.save(failed);

        if (ticketRepository.findByTicketId(saga.ticketId()).isEmpty()) {
            WageringTicket ticket = new WageringTicket(
                    saga.ticketId(),
                    saga.requestId(),
                    saga.correlationId(),
                    saga.accountId(),
                    saga.channel(),
                    saga.currency(),
                    occurredAt,
                    TicketStatus.REJECTED,
                    0,
                    saga.betDescriptors().size(),
                    List.of()
            );
            ticketRepository.save(ticket);
        }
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
                : UUID.randomUUID().toString();
        BetSelectionDescriptor selectionDescriptor = new BetSelectionDescriptor(
                selection.poolType(),
                selection.selectionFormat(),
                selection.placeMasks(),
                selection.lineCount(),
                selection.metadata()
        );

        return new BetDescriptor(
                betId,
                command.poolId(),
                command.stakeFraction(),
                command.baseStake(),
                command.combinationsCount(),
                command.totalStake(),
                selectionDescriptor
        );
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
        return UUID.randomUUID().toString();
    }

    private void publishBetRequested(String ticketId,
                                     String correlationId,
                                     PlaceBetCommand command,
                                     BetDescriptor descriptor,
                                     Instant occurredAt) {
        BetPlacementRequestedData payload = new BetPlacementRequestedData(
                descriptor.betId(),
                command.accountId(),
                descriptor.poolId(),
                descriptor.totalStake(),
                occurredAt
        );

        EventEnvelope<BetPlacementRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_BET_REQUESTED,
                EVENT_VERSION,
                occurredAt,
                correlationId,
                EVENT_SOURCE,
                payload
        );
        eventGateway.publishBetRequested(envelope);
    }

    private void publishWalletDebitRequested(BetPlacementSaga saga, Instant now) {
        WalletDebitRequestedData payload = new WalletDebitRequestedData(
                saga.walletId(),
                saga.accountId(),
                saga.totalStake(),
                saga.currency(),
                saga.ticketId(),
                now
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
                                              BigDecimal amount,
                                              String reason,
                                              Instant requestedAt) {
        WalletRefundRequestedData payload = new WalletRefundRequestedData(
                UUID.randomUUID().toString(),
                saga.walletId(),
                saga.accountId(),
                amount,
                saga.currency(),
                saga.ticketId(),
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

    private BigDecimal resolveRefundAmount(BetPlacementSaga saga, String betId) {
        return saga.betDescriptors().stream()
                .filter(descriptor -> descriptor.betId().equals(betId))
                .map(BetDescriptor::totalStake)
                .findFirst()
                .orElse(saga.totalStake());
    }

    private void publishBetPlaced(String ticketId,
                                  String correlationId,
                                  com.zero.common.domain.bets.Bet bet,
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
}
