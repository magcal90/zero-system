package com.zero.wagering.domain.application.service;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.Bet;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.wagering.domain.core.BetDescriptor;
import com.zero.wagering.domain.core.BetPlacementRequest;
import com.zero.wagering.domain.core.BetPlacementResult;
import com.zero.wagering.domain.core.BetPlacementService;
import com.zero.wagering.domain.core.BetSelectionDescriptor;
import com.zero.wagering.domain.core.DefaultBetPlacementService;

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

    private static final String EVENT_TYPE_BET_PLACED = "betting.bet.placed.v1";
    private static final String EVENT_VERSION_V1 = "v1";
    private static final String EVENT_SOURCE = "wagering-service";

    private final BetPlacementService placementService;
    private final TicketRepository ticketRepository;
    private final WageringEventGateway eventGateway;
    private final Clock clock;

    public PlaceBetApplicationService(BetPlacementService placementService,
                                      TicketRepository ticketRepository,
                                      WageringEventGateway eventGateway,
                                      Clock clock) {
        this.placementService = placementService;
        this.ticketRepository = ticketRepository;
        this.eventGateway = eventGateway;
        this.clock = clock;
    }

    public PlaceBetApplicationService(TicketRepository ticketRepository,
                                      WageringEventGateway eventGateway) {
        this(new DefaultBetPlacementService(), ticketRepository, eventGateway, Clock.systemUTC());
    }

    public PlaceBetResult placeBet(PlaceBetCommand command) {
        Optional<PlaceBetResult> idempotent = findExistingTicket(command);
        if (idempotent.isPresent()) {
            return idempotent.get();
        }

        String ticketId = command.ticketId() != null ? command.ticketId() : UUID.randomUUID().toString();
        String correlationId = resolveCorrelationId(command, ticketId);
        Instant now = clock.instant();

        BetPlacementRequest request = new BetPlacementRequest(
                ticketId,
                command.requestId(),
                correlationId,
                command.accountId(),
                command.channel(),
                command.currency(),
                mapDescriptors(command.bets())
        );

        BetPlacementResult result = placementService.placeTicket(request);
        List<Bet> acceptedBets = result.acceptedBets();
        int acceptedCount = acceptedBets.size();
        int rejectedCount = Math.max(0, command.bets().size() - acceptedCount);
        TicketStatus status = resolveStatus(acceptedCount, rejectedCount);

        WageringTicket ticket = new WageringTicket(
                ticketId,
                command.requestId(),
                correlationId,
                command.accountId(),
                command.channel(),
                command.currency(),
                now,
                status,
                acceptedCount,
                rejectedCount,
                acceptedBets
        );
        ticketRepository.save(ticket);

        acceptedBets.forEach(bet -> publishBetPlaced(ticketId, correlationId, bet, now, command));

        return new PlaceBetResult(ticketId, correlationId, now, status, acceptedCount, rejectedCount, acceptedBets);
    }

    private void publishBetPlaced(String ticketId,
                                  String correlationId,
                                  Bet bet,
                                  Instant occurredAt,
                                  PlaceBetCommand command) {
        BetSelection selection = bet.selections().isEmpty() ? null : bet.selections().get(0);
        BetPlacedData payload = new BetPlacedData(
                ticketId,
                bet.betId(),
                bet.accountId(),
                bet.poolId(),
                selection,
                bet.totalStake(),
                command.currency(),
                command.channel(),
                bet.status().name(),
                occurredAt
        );

        EventEnvelope<BetPlacedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_BET_PLACED,
                EVENT_VERSION_V1,
                occurredAt,
                correlationId,
                EVENT_SOURCE,
                payload
        );

        eventGateway.publishBetPlaced(envelope);
    }

    private List<BetDescriptor> mapDescriptors(List<BetEntryCommand> betCommands) {
        return betCommands.stream()
                .map(this::mapDescriptor)
                .collect(Collectors.toList());
    }

    private BetDescriptor mapDescriptor(BetEntryCommand command) {
        BetSelectionCommand selection = command.selection();
        BetSelectionDescriptor selectionDescriptor = new BetSelectionDescriptor(
                selection.poolType(),
                selection.selectionFormat(),
                selection.placeMasks(),
                selection.lineCount(),
                selection.metadata()
        );

        return new BetDescriptor(
                command.betId(),
                command.poolId(),
                command.stakeFraction(),
                command.baseStake(),
                command.combinationsCount(),
                command.totalStake(),
                selectionDescriptor
        );
    }

    private Optional<PlaceBetResult> findExistingTicket(PlaceBetCommand command) {
        if (command.requestId() == null || command.requestId().isBlank()) {
            return Optional.empty();
        }
        return ticketRepository.findByRequestId(command.requestId()).map(this::toResult);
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

    private String resolveCorrelationId(PlaceBetCommand command, String ticketId) {
        if (command.correlationId() != null && !command.correlationId().isBlank()) {
            return command.correlationId();
        }
        if (command.requestId() != null && !command.requestId().isBlank()) {
            return command.requestId();
        }
        return ticketId;
    }
}
