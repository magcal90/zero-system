package com.zero.settlement.domain.application.service;

import com.zero.common.domain.SelectionIndexResolver;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
import com.zero.settlement.domain.core.BetSettlementOutcome;
import com.zero.settlement.domain.core.PlaceForecastDeadHeatTable;
import com.zero.settlement.domain.core.SettlementBet;
import com.zero.settlement.domain.core.SettlementCalculator;
import com.zero.settlement.domain.core.SettlementComputation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class SettlementProcessingService {

    private static final String EVENT_TYPE_BET_SETTLED = "betting.bet.settled.v1";
    private static final String EVENT_TYPE_SETTLEMENT_COMPLETED = "betting.settlement.completed.v1";

    private final SettlementRepository repository;
    private final SettlementEventGateway eventGateway;
    private final WalletSettlementGateway walletGateway;
    private final SettlementCalculator calculator;
    private final PlaceForecastDeadHeatTable deadHeatTable;
    private final Clock clock;

    public SettlementProcessingService(SettlementRepository repository,
                                       SettlementEventGateway eventGateway,
                                       WalletSettlementGateway walletGateway,
                                       SettlementCalculator calculator,
                                       PlaceForecastDeadHeatTable deadHeatTable,
                                       Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.eventGateway = Objects.requireNonNull(eventGateway, "eventGateway");
        this.walletGateway = Objects.requireNonNull(walletGateway, "walletGateway");
        this.calculator = Objects.requireNonNull(calculator, "calculator");
        this.deadHeatTable = Objects.requireNonNull(deadHeatTable, "deadHeatTable");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public SettlementProcessingService(SettlementRepository repository,
                                       SettlementEventGateway eventGateway) {
        this(repository, eventGateway, WalletSettlementGateway.noop(), new SettlementCalculator(), PlaceForecastDeadHeatTable.loadDefault(), Clock.systemUTC());
    }

    public SettlementProcessingService(SettlementRepository repository,
                                       SettlementEventGateway eventGateway,
                                       SettlementCalculator calculator,
                                       Clock clock) {
        this(repository, eventGateway, WalletSettlementGateway.noop(), calculator, PlaceForecastDeadHeatTable.loadDefault(), clock);
    }

    public SettlementProcessingService(SettlementRepository repository,
                                       SettlementEventGateway eventGateway,
                                       WalletSettlementGateway walletGateway,
                                       SettlementCalculator calculator,
                                       Clock clock) {
        this(repository, eventGateway, walletGateway, calculator, PlaceForecastDeadHeatTable.loadDefault(), clock);
    }

    public PlaceForecastDeadHeatTable deadHeatTable() {
        return deadHeatTable;
    }

    public void recordRegisteredBet(BetRegisteredData betRegistered) {
        BigDecimal stake = betRegistered.stake() != null ? betRegistered.stake() : BigDecimal.ZERO;
        SettlementBet bet = new SettlementBet(
                betRegistered.betId(),
                betRegistered.ticketId(),
                betRegistered.accountId(),
                betRegistered.poolId(),
                betRegistered.selectionIndex(),
                stake,
                betRegistered.currency()
        );
        repository.saveBet(bet);
    }

    public void recordBet(BetPlacedData betPlaced) {
        int selectionIndex = SelectionIndexResolver.resolve(betPlaced.selection()).orElse(-1);

        SettlementBet bet = new SettlementBet(
                betPlaced.betId(),
                betPlaced.ticketId(),
                betPlaced.accountId(),
                betPlaced.poolId(),
                selectionIndex,
                betPlaced.totalStake() == null ? BigDecimal.ZERO : betPlaced.totalStake(),
                betPlaced.currency()
        );
        repository.saveBet(bet);
    }

    @Transactional
    public void settle(DividendDeclaredData dividend) {
        List<SettlementBet> bets = repository.findBetsByPoolId(dividend.poolId());
        Instant settledAt = Instant.now(clock);
        String settlementId = UUID.randomUUID().toString();
        String currency = resolveCurrency(dividend, bets);

        SettlementComputation computation = calculator.settle(bets, dividend.dividends(), settledAt);

        repository.recordSettlement(
                settlementId,
                dividend.poolId(),
                bets,
                computation.outcomes(),
                computation.totalPayout(),
                currency,
                settledAt
        );

        emitBetSettledEvents(settlementId, bets, computation.outcomes(), dividend, currency, settledAt);
        emitSettlementCompletedEvent(settlementId, dividend, computation, bets.size(), currency, settledAt);
    }

    private void emitBetSettledEvents(String settlementId,
                                      List<SettlementBet> bets,
                                      List<BetSettlementOutcome> outcomes,
                                      DividendDeclaredData dividend,
                                      String currency,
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
                    currency,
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
            publishWalletInstructions(envelope);
            eventGateway.publishBetSettled(envelope);
        }
    }

    private void emitSettlementCompletedEvent(String settlementId,
                                               DividendDeclaredData dividend,
                                               SettlementComputation computation,
                                               int totalBets,
                                               String currency,
                                               Instant settledAt) {
        SettlementCompletedData payload = new SettlementCompletedData(
                settlementId,
                dividend.poolId(),
                computation.totalPayout(),
                (long) totalBets,
                "COMPLETED",
                settledAt,
                currency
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

    private void publishWalletInstructions(EventEnvelope<BetSettledData> envelope) {
        BetSettledData payload = envelope.payload();
        if (payload.payoutAmount() != null && payload.payoutAmount().signum() > 0) {
            walletGateway.requestPayout(envelope);
        }
        if (payload.refundAmount() != null && payload.refundAmount().signum() > 0) {
            walletGateway.requestRefund(envelope);
        }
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

}
