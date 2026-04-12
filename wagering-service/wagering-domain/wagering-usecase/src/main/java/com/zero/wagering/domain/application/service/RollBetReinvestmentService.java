package com.zero.wagering.domain.application.service;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class RollBetReinvestmentService {

    private static final String EVENT_TYPE_BET_PLACED = "betting.bet.placed.v1";
    private static final String EVENT_TYPE_POOL_REGISTER_REQUESTED = "pool.register.requested.v1";
    private static final String EVENT_VERSION = "v1";
    private static final String EVENT_SOURCE = "wagering-service";

    private final WageringEventGateway eventGateway;
    private final Clock clock;

    public RollBetReinvestmentService(WageringEventGateway eventGateway, Clock clock) {
        this.eventGateway = eventGateway;
        this.clock = clock;
    }

    public void continueRollBet(RollBetContinuationCommand command) {
        Instant occurredAt = Instant.now(clock);
        String betId = deterministicId("roll-bet-leg", command.rollBetId(), command.toLeg());
        String ticketId = deterministicId("roll-bet-ticket", command.rollBetId(), 0);
        String betPlacedEventId = deterministicId("roll-bet-bet-placed-event", command.rollBetId(), command.toLeg());
        String poolRequestEventId = deterministicId("roll-bet-pool-request-event", command.rollBetId(), command.toLeg());
        BetSelection selection = new BetSelection(
                BetPoolType.ROLL_WIN,
                resolveSelectionFormat(command.selectionFormat()),
                command.placeMasks(),
                command.lineCount(),
                Map.of(
                        "rollBetId", command.rollBetId(),
                        "legNumber", Integer.toString(command.toLeg()),
                        "totalLegs", Integer.toString(command.totalLegs())
                )
        );

        BetPlacedData betPlaced = new BetPlacedData(
                ticketId,
                betId,
                command.accountId(),
                command.poolId(),
                selection,
                command.stakeAmount(),
                command.currency(),
                command.channel(),
                "ACCEPTED",
                occurredAt
        );
        eventGateway.publishBetPlaced(new EventEnvelope<>(
                betPlacedEventId,
                EVENT_TYPE_BET_PLACED,
                EVENT_VERSION,
                occurredAt,
                command.rollBetId(),
                EVENT_SOURCE,
                betPlaced
        ));

        PoolRegistrationRequestedData poolRequest = new PoolRegistrationRequestedData(
                ticketId,
                betId,
                command.accountId(),
                command.poolId(),
                null,
                BetPoolType.ROLL_WIN,
                List.of(selection),
                command.stakeAmount(),
                BigDecimal.ONE,
                1,
                command.stakeAmount(),
                command.channel(),
                command.currency(),
                occurredAt
        );
        eventGateway.publishPoolRegistrationRequested(new EventEnvelope<>(
                poolRequestEventId,
                EVENT_TYPE_POOL_REGISTER_REQUESTED,
                EVENT_VERSION,
                occurredAt,
                command.rollBetId(),
                EVENT_SOURCE,
                poolRequest
        ));
    }

    private String deterministicId(String prefix, String rollBetId, int toLeg) {
        String seed = prefix + ":" + rollBetId + ":" + toLeg;
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private SelectionFormat resolveSelectionFormat(String raw) {
        try {
            return SelectionFormat.valueOf(raw == null ? "SIMPLE" : raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return SelectionFormat.SIMPLE;
        }
    }
}
