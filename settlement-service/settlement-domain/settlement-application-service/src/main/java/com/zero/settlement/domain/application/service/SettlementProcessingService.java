package com.zero.settlement.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
import com.zero.settlement.domain.core.BetSettlementOutcome;
import com.zero.settlement.domain.core.PlaceForecastDeadHeatTable;
import com.zero.settlement.domain.core.SettlementBet;
import com.zero.settlement.domain.core.SettlementCalculator;
import com.zero.settlement.domain.core.SettlementComputation;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class SettlementProcessingService {

    private static final String EVENT_TYPE_BET_SETTLED = "betting.bet.settled.v1";
    private static final String EVENT_TYPE_SETTLEMENT_COMPLETED = "betting.settlement.completed.v1";

    private final SettlementRepository repository;
    private final SettlementEventGateway eventGateway;
    private final SettlementCalculator calculator;
    private final PlaceForecastDeadHeatTable deadHeatTable;
    private final Clock clock;

    public SettlementProcessingService(SettlementRepository repository,
                                       SettlementEventGateway eventGateway,
                                       SettlementCalculator calculator,
                                       PlaceForecastDeadHeatTable deadHeatTable,
                                       Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.eventGateway = Objects.requireNonNull(eventGateway, "eventGateway");
        this.calculator = Objects.requireNonNull(calculator, "calculator");
        this.deadHeatTable = Objects.requireNonNull(deadHeatTable, "deadHeatTable");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public SettlementProcessingService(SettlementRepository repository,
                                       SettlementEventGateway eventGateway) {
        this(repository, eventGateway, new SettlementCalculator(), PlaceForecastDeadHeatTable.loadDefault(), Clock.systemUTC());
    }

    public SettlementProcessingService(SettlementRepository repository,
                                       SettlementEventGateway eventGateway,
                                       SettlementCalculator calculator,
                                       Clock clock) {
        this(repository, eventGateway, calculator, PlaceForecastDeadHeatTable.loadDefault(), clock);
    }

    public PlaceForecastDeadHeatTable deadHeatTable() {
        return deadHeatTable;
    }

    public void recordBet(BetPlacedData betPlaced) {
        SettlementBet bet = new SettlementBet(
                betPlaced.betId(),
                betPlaced.ticketId(),
                betPlaced.accountId(),
                betPlaced.poolId(),
                deriveSelectionIndex(betPlaced),
                betPlaced.totalStake() == null ? BigDecimal.ZERO : betPlaced.totalStake(),
                betPlaced.currency()
        );
        repository.saveBet(bet);
    }

    public void settle(DividendDeclaredData dividend) {
        List<SettlementBet> bets = repository.findBetsByPoolId(dividend.poolId());
        Instant settledAt = Instant.now(clock);
        String settlementId = UUID.randomUUID().toString();

        SettlementComputation computation = calculator.settle(bets, dividend.dividends(), settledAt);

        repository.recordSettlement(
                settlementId,
                dividend.poolId(),
                bets,
                computation.outcomes(),
                computation.totalPayout(),
                resolveCurrency(dividend, bets),
                settledAt
        );

        emitBetSettledEvents(settlementId, bets, computation.outcomes(), dividend, settledAt);
        emitSettlementCompletedEvent(settlementId, dividend, computation, bets.size(), settledAt);
    }

    private void emitBetSettledEvents(String settlementId,
                                      List<SettlementBet> bets,
                                      List<BetSettlementOutcome> outcomes,
                                      DividendDeclaredData dividend,
                                      Instant settledAt) {
        Map<String, SettlementBet> betIndex = bets.stream()
                .collect(java.util.stream.Collectors.toMap(SettlementBet::betId, bet -> bet));

        for (BetSettlementOutcome outcome : outcomes) {
            SettlementBet bet = betIndex.get(outcome.betId());
            if (bet == null) {
                continue;
            }
            BetSettledData payload = new BetSettledData(
                    bet.betId(),
                    bet.ticketId(),
                    bet.accountId(),
                    bet.poolId(),
                    settlementId,
                    outcome.status(),
                    outcome.payout(),
                    outcome.refund(),
                    resolveCurrency(dividend, bets),
                    settledAt
            );
            EventEnvelope<BetSettledData> envelope = new EventEnvelope<>(
                    UUID.randomUUID().toString(),
                    EVENT_TYPE_BET_SETTLED,
                    "v1",
                    settledAt,
                    bet.poolId(),
                    "settlement-service",
                    payload
            );
            eventGateway.publishBetSettled(envelope);
        }
    }

    private void emitSettlementCompletedEvent(String settlementId,
                                               DividendDeclaredData dividend,
                                               SettlementComputation computation,
                                               int totalBets,
                                               Instant settledAt) {
        SettlementCompletedData payload = new SettlementCompletedData(
                settlementId,
                dividend.poolId(),
                computation.totalPayout(),
                (long) totalBets,
                "COMPLETED",
                settledAt,
                dividend.currency()
        );

        EventEnvelope<SettlementCompletedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_SETTLEMENT_COMPLETED,
                "v1",
                settledAt,
                dividend.poolId(),
                "settlement-service",
                payload
        );
        eventGateway.publishSettlementCompleted(envelope);
    }

    private String resolveCurrency(DividendDeclaredData dividend, List<SettlementBet> bets) {
        if (dividend.currency() != null && !dividend.currency().isBlank()) {
            return dividend.currency();
        }
        return bets.stream()
                .map(SettlementBet::currency)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private int deriveSelectionIndex(BetPlacedData betPlaced) {
        if (betPlaced.selection() == null) {
            return -1;
        }
        return selectionFromMetadata(betPlaced).orElseGet(() -> maskToSelection(betPlaced));
    }

    private Optional<Integer> selectionFromMetadata(BetPlacedData betPlaced) {
        if (betPlaced.selection().metadata() == null) {
            return Optional.empty();
        }
        for (String key : List.of("runner", "selection", "position")) {
            String value = betPlaced.selection().metadata().get(key);
            if (value != null) {
                try {
                    return Optional.of(Integer.parseInt(value));
                } catch (NumberFormatException ignored) {
                    // fall through and continue
                }
            }
        }
        return Optional.empty();
    }

    private int maskToSelection(BetPlacedData betPlaced) {
        List<Long> masks = betPlaced.selection().placeMasks();
        if (masks.isEmpty()) {
            return -1;
        }
        long mask = masks.getFirst();
        int trailingZeros = Long.numberOfTrailingZeros(mask);
        return trailingZeros + 1;
    }
}
