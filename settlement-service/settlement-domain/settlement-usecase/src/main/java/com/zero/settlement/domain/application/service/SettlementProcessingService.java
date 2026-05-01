package com.zero.settlement.domain.application.service;

import com.zero.common.domain.SelectionIndexResolver;
import com.zero.common.domain.bets.BetSelectionExpander;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.CanonicalSelectionRef;
import com.zero.common.domain.bets.ExpandedSelection;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.settlement.BetAdjustmentComputedData;
import com.zero.common.domain.events.settlement.BetAdjustmentReason;
import com.zero.common.domain.events.settlement.LegSettledData;
import com.zero.common.domain.events.settlement.LegSettlementOutcome;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
import com.zero.settlement.domain.application.service.model.SettledBetBasis;
import com.zero.settlement.domain.core.BetSettlementOutcome;
import com.zero.settlement.domain.core.PlaceForecastDeadHeatTable;
import com.zero.settlement.domain.core.SettlementBet;
import com.zero.settlement.domain.core.SettlementCalculator;
import com.zero.settlement.domain.core.SettlementComputation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.nio.charset.StandardCharsets;

public class SettlementProcessingService {

    private static final Logger LOGGER = LoggerFactory.getLogger(SettlementProcessingService.class);
    private static final String EVENT_TYPE_BET_SETTLED = "betting.bet.settled.v1";
    private static final String EVENT_TYPE_LEG_SETTLED = "leg.settled.v1";
    private static final String EVENT_TYPE_SETTLEMENT_COMPLETED = "betting.settlement.completed.v1";
    private static final String EVENT_TYPE_BET_ADJUSTMENT_COMPUTED = "bet-adjustment.computed.v1";
    private static final String CHANNEL_WALLET_ACCOUNT = "WALLET_ACCOUNT";
    private static final String CHANNEL_RETAIL_CASH = "RETAIL_CASH";
    private static final String FINALITY_RECTIFIABLE = "RECTIFIABLE";
    private static final String FINALITY_BETTOR_FINAL = "BETTOR_FINAL";
    private static final String KEY_LEG_NUMBER = "legNumber";
    private static final String KEY_LEG_NUMBER_SNAKE = "leg_number";
    private static final String KEY_TOTAL_LEGS = "totalLegs";
    private static final String KEY_TOTAL_LEGS_SNAKE = "total_legs";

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
        recordRegisteredBet(betRegistered, null);
    }

    public void recordRegisteredBet(BetRegisteredData betRegistered, String correlationId) {
        BigDecimal stake = betRegistered.stake() != null ? betRegistered.stake() : BigDecimal.ZERO;
        CanonicalSelectionRef selectionRef = selectionRef(
                betRegistered.selectionMask1(),
                betRegistered.selectionMask2(),
                betRegistered.selectionMask3(),
                betRegistered.selectionMask4()
        );
        if (selectionRef == null && betRegistered.selectionKey() != null && !betRegistered.selectionKey().isBlank()) {
            selectionRef = CanonicalSelectionRef.fromSelectionKey(betRegistered.selectionKey()).orElse(null);
        }
        if (selectionRef == null) {
            throw new IllegalArgumentException(
                    "BetRegisteredData for betId=%s must include canonical selectionKey or selection masks"
                            .formatted(betRegistered.betId())
            );
        }
        SettlementBet bet = new SettlementBet(
                betRegistered.betId(),
                betRegistered.ticketId(),
                betRegistered.accountId(),
                correlationId,
                betRegistered.poolId(),
                -1,
                betRegistered.selectionKey(),
                selectionRef,
                stake,
                betRegistered.currency(),
                resolvePayoutChannel(null, betRegistered.accountId()),
                resolveBettorFinality(null, betRegistered.accountId()),
                false,
                null,
                null
        );
        repository.saveBet(bet);
    }

    public void recordBet(BetPlacedData betPlaced) {
        recordBet(betPlaced, null);
    }

    public void recordBet(BetPlacedData betPlaced, String correlationId) {
        boolean rollBet = betPlaced.selection() != null && betPlaced.selection().poolType() == BetPoolType.ROLL_WIN;
        Map<String, String> metadata = betPlaced.selection() != null ? betPlaced.selection().metadata() : null;
        Integer legNumber = parsePositiveInt(metadata, KEY_LEG_NUMBER, KEY_LEG_NUMBER_SNAKE);
        Integer totalLegs = parsePositiveInt(metadata, KEY_TOTAL_LEGS, KEY_TOTAL_LEGS_SNAKE);
        ensureRollLegMetadataIntegrity(rollBet, legNumber, totalLegs, betPlaced.betId());

        List<ExpandedSelection> expandedSelections = expandedSettlementSelections(betPlaced, rollBet);
        if (!rollBet && expandedSelections.size() > 1) {
            BigDecimal stake = betPlaced.totalStake() == null ? BigDecimal.ZERO : betPlaced.totalStake();
            BigDecimal stakeShare = stake.divide(BigDecimal.valueOf(expandedSelections.size()), 6, RoundingMode.HALF_UP);
            for (ExpandedSelection expandedSelection : expandedSelections) {
                repository.saveBet(toSettlementBet(
                        betPlaced,
                        correlationId,
                        derivedSettlementBetId(betPlaced.betId(), expandedSelection.selectionKey()),
                        -1,
                        expandedSelection.selectionKey(),
                        expandedSelection.selectionRef(),
                        stakeShare,
                        false,
                        legNumber,
                        totalLegs
                ));
            }
            return;
        }

        int selectionIndex = resolveSettlementSelectionIndex(betPlaced);
        String selectionKey = resolveSettlementSelectionKey(betPlaced);
        CanonicalSelectionRef selectionRef = resolveSettlementSelectionRef(betPlaced, selectionKey);
        SettlementBet bet = new SettlementBet(
                betPlaced.betId(),
                betPlaced.ticketId(),
                betPlaced.accountId(),
                correlationId,
                betPlaced.poolId(),
                selectionIndex,
                selectionKey,
                selectionRef,
                betPlaced.totalStake() == null ? BigDecimal.ZERO : betPlaced.totalStake(),
                betPlaced.currency(),
                resolvePayoutChannel(betPlaced.channel(), betPlaced.accountId()),
                resolveBettorFinality(betPlaced.channel(), betPlaced.accountId()),
                rollBet,
                legNumber,
                totalLegs
        );
        repository.saveBet(bet);
    }

    private SettlementBet toSettlementBet(BetPlacedData betPlaced,
                                          String correlationId,
                                          String settlementBetId,
                                          int selectionIndex,
                                          String selectionKey,
                                          CanonicalSelectionRef selectionRef,
                                          BigDecimal stake,
                                          boolean rollBet,
                                          Integer legNumber,
                                          Integer totalLegs) {
        return new SettlementBet(
                settlementBetId,
                betPlaced.ticketId(),
                betPlaced.accountId(),
                correlationId,
                betPlaced.poolId(),
                selectionIndex,
                selectionKey,
                selectionRef,
                stake,
                betPlaced.currency(),
                resolvePayoutChannel(betPlaced.channel(), betPlaced.accountId()),
                resolveBettorFinality(betPlaced.channel(), betPlaced.accountId()),
                rollBet,
                legNumber,
                totalLegs
        );
    }

    private List<ExpandedSelection> expandedSettlementSelections(BetPlacedData betPlaced, boolean rollBet) {
        if (rollBet || betPlaced.selection() == null) {
            return List.of();
        }
        return BetSelectionExpander.expand(betPlaced.selection());
    }

    private String derivedSettlementBetId(String betId, String selectionKey) {
        return betId + "::" + selectionKey;
    }

    private int resolveSettlementSelectionIndex(BetPlacedData betPlaced) {
        if (betPlaced.selection() == null) {
            return -1;
        }
        if (betPlaced.selection().poolType() == BetPoolType.ROLL_WIN) {
            return SelectionIndexResolver.resolve(betPlaced.selection()).orElse(-1);
        }
        return -1;
    }

    private String resolveSettlementSelectionKey(BetPlacedData betPlaced) {
        if (betPlaced.selection() == null || betPlaced.selection().poolType() == BetPoolType.ROLL_WIN) {
            return null;
        }
        List<ExpandedSelection> expandedSelections = BetSelectionExpander.expand(betPlaced.selection());
        return expandedSelections.size() == 1 ? expandedSelections.getFirst().selectionKey() : null;
    }

    private CanonicalSelectionRef resolveSettlementSelectionRef(BetPlacedData betPlaced, String selectionKey) {
        if (betPlaced.selection() == null) {
            return null;
        }
        if (selectionKey != null && !selectionKey.isBlank()) {
            return CanonicalSelectionRef.fromSelectionKey(selectionKey).orElse(null);
        }
        if (betPlaced.selection().poolType() == BetPoolType.ROLL_WIN
                && betPlaced.selection().placeMasks() != null
                && !betPlaced.selection().placeMasks().isEmpty()) {
            Long firstMask = betPlaced.selection().placeMasks().getFirst();
            if (firstMask != null && firstMask > 0) {
                return CanonicalSelectionRef.unordered(List.of(firstMask));
            }
        }
        return null;
    }

    private void ensureRollLegMetadataIntegrity(boolean rollBet,
                                                Integer legNumber,
                                                Integer totalLegs,
                                                String betId) {
        if (!rollBet) {
            return;
        }
        if (legNumber == null || totalLegs == null) {
            throw new IllegalArgumentException(
                    "ROLL_WIN bet %s requires both legNumber and totalLegs metadata".formatted(betId));
        }
    }

    public void recognizeCorrectedResult(String eventId,
                                         String raceId,
                                         int previousResultVersion,
                                         int correctedResultVersion,
                                         Instant correctedAt) {
        // RECT-002 bounded activation: corrected result contracts are active, but downstream adjustment/recovery
        // execution remains gated for later slices.
        LOGGER.info("Recognized corrected result eventId={} raceId={} previousVersion={} correctedVersion={} correctedAt={} (gated no-op)",
                eventId,
                raceId,
                previousResultVersion,
                correctedResultVersion,
                correctedAt);
    }

    @Transactional
    public void settle(DividendDeclaredData dividend) {
        settleInternal(dividend);
    }

    @Transactional
    public void settle(EventEnvelope<DividendDeclaredData> dividendEnvelope) {
        Objects.requireNonNull(dividendEnvelope, "dividendEnvelope");
        settleInternal(dividendEnvelope.payload(), dividendEnvelope.eventId());
    }

    private void settleInternal(DividendDeclaredData dividend) {
        settleInternal(dividend, null);
    }

    private void settleInternal(DividendDeclaredData dividend, String causationId) {
        if (dividend.dividendVersion() > 1) {
            rectify(dividend);
            return;
        }

        List<SettlementBet> bets = repository.findBetsByPoolId(dividend.poolId());
        if (bets.isEmpty()) {
            return;
        }
        Instant settledAt = Instant.now(clock);
        String settlementId = UUID.randomUUID().toString();
        String currency = resolveCurrency(dividend, bets);
        Map<CanonicalSelectionRef, BigDecimal> selectionRefDividends = selectionRefDividends(dividend);
        if (selectionRefDividends.isEmpty() && dividend.dividends() != null && !dividend.dividends().isEmpty()) {
            selectionRefDividends = selectionRefDividendsFromIndexDividends(bets, dividend.dividends());
        }

        SettlementComputation computation = calculator.settle(
                bets,
                dividend.dividends(),
                selectionRefDividends,
                settledAt
        );

        repository.recordSettlement(
                settlementId,
                dividend.poolId(),
                dividend.raceId(),
                bets,
                computation.outcomes(),
                computation.totalPayout(),
                currency,
                settledAt,
                dividend.resultVersion(),
                dividend.dividendVersion(),
                dividend.previousDividendVersion()
        );

        emitBetSettledEvents(settlementId, bets, computation.outcomes(), dividend, currency, settledAt, causationId);
        emitSettlementCompletedEvent(settlementId, dividend, computation, bets.size(), currency, settledAt, causationId);
    }

    private void rectify(DividendDeclaredData dividend) {
        int fromDividendVersion = dividend.previousDividendVersion();
        int toDividendVersion = dividend.dividendVersion();

        if (fromDividendVersion < 1) {
            LOGGER.warn("Skipping rectification for poolId={} raceId={} because previousDividendVersion={} is invalid",
                    dividend.poolId(), dividend.raceId(), fromDividendVersion);
            return;
        }
        if (repository.hasSettledBetsForPoolAndDividendVersion(dividend.poolId(), toDividendVersion)) {
            LOGGER.info("Rectification duplicate replay ignored for poolId={} raceId={} toDividendVersion={}",
                    dividend.poolId(), dividend.raceId(), toDividendVersion);
            return;
        }

        List<SettledBetBasis> priorBasis = repository.findSettledBetsByPoolIdAndDividendVersion(
                dividend.poolId(),
                fromDividendVersion
        );
        if (priorBasis.isEmpty()) {
            LOGGER.warn("Skipping rectification for poolId={} raceId={} fromDividendVersion={} because no prior settled basis exists",
                    dividend.poolId(), dividend.raceId(), fromDividendVersion);
            return;
        }

        Instant settledAt = Instant.now(clock);
        List<SettlementBet> bets = priorBasis.stream()
                .map(this::toSettlementBet)
                .toList();
        Map<CanonicalSelectionRef, BigDecimal> selectionRefDividends = selectionRefDividends(dividend);
        if (selectionRefDividends.isEmpty() && dividend.dividends() != null && !dividend.dividends().isEmpty()) {
            selectionRefDividends = selectionRefDividendsFromIndexDividends(bets, dividend.dividends());
        }
        SettlementComputation corrected = calculator.settle(
                bets,
                dividend.dividends(),
                selectionRefDividends,
                settledAt
        );
        Map<String, BetSettlementOutcome> correctedOutcomesByBetId = corrected.outcomes().stream()
                .collect(java.util.stream.Collectors.toMap(BetSettlementOutcome::betId, outcome -> outcome));

        for (SettledBetBasis basis : priorBasis) {
            if (!isWalletRectifiable(basis)) {
                continue;
            }
            BetSettlementOutcome correctedOutcome = correctedOutcomesByBetId.get(basis.betId());
            if (correctedOutcome == null) {
                continue;
            }
            BigDecimal oldPayout = scaleMoney(basis.payout());
            BigDecimal newPayout = scaleMoney(correctedOutcome.payout());
            BigDecimal delta = scaleMoney(newPayout.subtract(oldPayout));
            if (delta.signum() == 0) {
                continue;
            }
            publishBetAdjustment(
                    basis,
                    dividend,
                    fromDividendVersion,
                    toDividendVersion,
                    oldPayout,
                    newPayout,
                    delta,
                    settledAt
            );
        }

        String settlementId = UUID.randomUUID().toString();
        String currency = resolveCurrency(dividend, bets);
        repository.recordSettlement(
                settlementId,
                dividend.poolId(),
                dividend.raceId(),
                bets,
                corrected.outcomes(),
                corrected.totalPayout(),
                currency,
                settledAt,
                dividend.resultVersion(),
                toDividendVersion,
                fromDividendVersion
        );
    }

    private Map<CanonicalSelectionRef, BigDecimal> selectionRefDividends(DividendDeclaredData dividend) {
        if (dividend == null || dividend.selectionDividends() == null || dividend.selectionDividends().isEmpty()) {
            return Map.of();
        }
        java.util.LinkedHashMap<CanonicalSelectionRef, BigDecimal> resolved = new java.util.LinkedHashMap<>();
        for (DividendDeclaredData.SelectionDividend entry : dividend.selectionDividends()) {
            if (entry == null || entry.dividend() == null) {
                continue;
            }
            CanonicalSelectionRef selectionRef = toSelectionRef(entry);
            if (selectionRef == null) {
                continue;
            }
            resolved.put(selectionRef, entry.dividend());
        }
        return Map.copyOf(resolved);
    }

    private Map<CanonicalSelectionRef, BigDecimal> selectionRefDividendsFromIndexDividends(List<SettlementBet> bets,
                                                                                            Map<Integer, BigDecimal> dividends) {
        if (bets == null || bets.isEmpty() || dividends == null || dividends.isEmpty()) {
            return Map.of();
        }
        java.util.LinkedHashMap<CanonicalSelectionRef, BigDecimal> resolved = new java.util.LinkedHashMap<>();
        for (SettlementBet bet : bets) {
            if (bet == null || bet.selectionRef() == null) {
                continue;
            }
            int index = selectionIndexForRef(bet.selectionRef());
            if (index < 0) {
                continue;
            }
            BigDecimal dividend = dividends.get(index);
            if (dividend != null) {
                resolved.putIfAbsent(bet.selectionRef(), dividend);
            }
        }
        return Map.copyOf(resolved);
    }

    private int selectionIndexForRef(CanonicalSelectionRef selectionRef) {
        if (selectionRef == null) {
            return -1;
        }
        if (!selectionRef.ordered()
                && selectionRef.selectionMask2() == 0L
                && selectionRef.selectionMask3() == 0L
                && selectionRef.selectionMask4() == 0L
                && Long.bitCount(selectionRef.selectionMask1()) == 1) {
            return Long.numberOfTrailingZeros(selectionRef.selectionMask1()) + 1;
        }
        String canonical = "SELREF:%d:%d:%d:%d:%s".formatted(
                selectionRef.selectionMask1(),
                selectionRef.selectionMask2(),
                selectionRef.selectionMask3(),
                selectionRef.selectionMask4(),
                selectionRef.ordered() ? "O" : "U"
        );
        return stablePositiveHash(canonical);
    }

    private int stablePositiveHash(String value) {
        int hashed = value.hashCode();
        if (hashed == Integer.MIN_VALUE) {
            return 1;
        }
        int positive = Math.abs(hashed);
        return positive == 0 ? 1 : positive;
    }

    private CanonicalSelectionRef toSelectionRef(DividendDeclaredData.SelectionDividend entry) {
        return selectionRef(entry.selectionMask1(), entry.selectionMask2(), entry.selectionMask3(), entry.selectionMask4());
    }

    private CanonicalSelectionRef selectionRef(long selectionMask1,
                                               long selectionMask2,
                                               long selectionMask3,
                                               long selectionMask4) {
        if (selectionMask1 == 0L && selectionMask2 == 0L && selectionMask3 == 0L && selectionMask4 == 0L) {
            return null;
        }
        boolean ordered = selectionMask2 != 0L || selectionMask3 != 0L || selectionMask4 != 0L;
        return new CanonicalSelectionRef(selectionMask1, selectionMask2, selectionMask3, selectionMask4, ordered);
    }

    private void emitBetSettledEvents(String settlementId,
                                      List<SettlementBet> bets,
                                      List<BetSettlementOutcome> outcomes,
                                      DividendDeclaredData dividend,
                                      String currency,
                                      Instant settledAt,
                                      String causationId) {
        Map<String, SettlementBet> betIndex = bets.stream()
                .collect(java.util.stream.Collectors.toMap(SettlementBet::betId, bet -> bet));

        for (BetSettlementOutcome outcome : outcomes) {
            SettlementBet bet = betIndex.get(outcome.betId());
            if (bet == null) {
                continue;
            }
            BetSettledData payload = BetSettledData.withSelectionRef(
                    bet.betId(),
                    bet.ticketId(),
                    bet.accountId(),
                    bet.poolId(),
                    settlementId,
                    bet.selectionKey(),
                    bet.selectionRef(),
                    outcome.status(),
                    outcome.payout(),
                    outcome.refund(),
                    currency,
                    settledAt
            );
            EventEnvelope.Builder<BetSettledData> envelopeBuilder = EventEnvelope.builder(
                    UUID.randomUUID().toString(),
                    EVENT_TYPE_BET_SETTLED,
                    "v1",
                    settledAt,
                    "settlement-service",
                    payload
            ).correlationId(settlementCorrelationId(bet))
                    .producedAt(settledAt)
                    .partitionKey(settlementCorrelationId(bet));
            if (causationId != null && !causationId.isBlank()) {
                envelopeBuilder.causationId(causationId);
            }
            EventEnvelope<BetSettledData> envelope = envelopeBuilder.build();
            publishWalletInstructions(envelope, bet, outcome);
            eventGateway.publishBetSettled(envelope);
            eventGateway.publishLegSettled(legSettledEnvelope(bet, dividend, outcome, currency, settledAt));
        }
    }

    private EventEnvelope<LegSettledData> legSettledEnvelope(SettlementBet bet,
                                                             DividendDeclaredData dividend,
                                                             BetSettlementOutcome outcome,
                                                             String currency,
                                                             Instant settledAt) {
        String workflowId = resolveWorkflowId(bet);
        int legNumber = resolveLegNumber(bet);
        boolean finalLeg = isFinalRollLeg(bet, legNumber, outcome);
        BigDecimal payout = scaleMoney(outcome.payout());
        BigDecimal refund = scaleMoney(outcome.refund());
        BigDecimal carryForward = isIntermediateRollLeg(bet, legNumber, outcome)
                ? payout.add(refund)
                : BigDecimal.ZERO;
        BigDecimal emittedPayout = isIntermediateRollLeg(bet, legNumber, outcome) ? BigDecimal.ZERO : payout;
        BigDecimal emittedRefund = isIntermediateRollLeg(bet, legNumber, outcome) ? BigDecimal.ZERO : refund;
        LegSettledData payload = new LegSettledData(
                workflowId,
                bet.betId(),
                bet.ticketId(),
                bet.poolId(),
                dividend.raceId(),
                legNumber,
                legOutcome(outcome.status()),
                carryForward,
                emittedPayout,
                emittedRefund,
                currency,
                finalLeg,
                settledAt,
                "derived-from-bet-settled"
        );
        return EventEnvelope.<LegSettledData>builder(
                        UUID.randomUUID().toString(),
                        EVENT_TYPE_LEG_SETTLED,
                        "v1",
                        settledAt,
                        "settlement-service",
                        payload
                )
                .correlationId(workflowId)
                .partitionKey(workflowId)
                .producedAt(settledAt)
                .build();
    }

    private String resolveWorkflowId(SettlementBet bet) {
        if (bet != null && bet.correlationId() != null && !bet.correlationId().isBlank()) {
            return bet.correlationId();
        }
        return deterministicWorkflowId(bet == null ? null : bet.betId());
    }

    private LegSettlementOutcome legOutcome(com.zero.common.domain.events.bets.BetSettlementStatus status) {
        if (status == null) {
            return LegSettlementOutcome.WIN;
        }
        return switch (status) {
            case WON -> LegSettlementOutcome.WIN;
            case LOST -> LegSettlementOutcome.LOSS;
            case REFUNDED -> LegSettlementOutcome.REFUND;
            case PARTIAL -> LegSettlementOutcome.WIN;
        };
    }

    private String deterministicWorkflowId(String betId) {
        String seed = (betId == null || betId.isBlank())
                ? UUID.randomUUID().toString()
                : betId;
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private void emitSettlementCompletedEvent(String settlementId,
                                               DividendDeclaredData dividend,
                                               SettlementComputation computation,
                                               int totalBets,
                                               String currency,
                                               Instant settledAt,
                                               String causationId) {
        SettlementCompletedData payload = new SettlementCompletedData(
                settlementId,
                dividend.poolId(),
                computation.totalPayout(),
                (long) totalBets,
                "COMPLETED",
                settledAt,
                currency
        );

        EventEnvelope.Builder<SettlementCompletedData> envelopeBuilder = EventEnvelope.builder(
                UUID.randomUUID().toString(),
                EVENT_TYPE_SETTLEMENT_COMPLETED,
                "v1",
                settledAt,
                "settlement-service",
                payload
        ).correlationId(dividend.poolId())
                .producedAt(settledAt)
                .partitionKey(dividend.poolId());
        if (causationId != null && !causationId.isBlank()) {
            envelopeBuilder.causationId(causationId);
        }
        eventGateway.publishSettlementCompleted(envelopeBuilder.build());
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

    private void publishWalletInstructions(EventEnvelope<BetSettledData> envelope,
                                           SettlementBet bet,
                                           BetSettlementOutcome outcome) {
        if (isIntermediateRollLeg(bet, resolveLegNumber(bet), outcome)) {
            return;
        }
        publishWalletInstructions(envelope);
    }

    private int resolveLegNumber(SettlementBet bet) {
        if (bet.legNumber() != null && bet.legNumber() > 0) {
            return bet.legNumber();
        }
        return 1;
    }

    private boolean isFinalRollLeg(SettlementBet bet, int legNumber, BetSettlementOutcome outcome) {
        if (!bet.rollBet()) {
            return false;
        }
        if (outcome.status() == com.zero.common.domain.events.bets.BetSettlementStatus.LOST) {
            return true;
        }
        if (bet.totalLegs() == null) {
            return false;
        }
        return legNumber >= bet.totalLegs();
    }

    private boolean isIntermediateRollLeg(SettlementBet bet, int legNumber, BetSettlementOutcome outcome) {
        if (!bet.rollBet()) {
            return false;
        }
        if (outcome.status() == com.zero.common.domain.events.bets.BetSettlementStatus.LOST) {
            return false;
        }
        if (bet.totalLegs() == null) {
            return false;
        }
        return legNumber < bet.totalLegs();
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
                // Ignore malformed values and continue fallback resolution.
            }
        }
        return null;
    }

    private void publishBetAdjustment(SettledBetBasis basis,
                                      DividendDeclaredData dividend,
                                      int fromDividendVersion,
                                      int toDividendVersion,
                                      BigDecimal oldPayout,
                                      BigDecimal newPayout,
                                      BigDecimal delta,
                                      Instant occurredAt) {
        BetAdjustmentComputedData payload = new BetAdjustmentComputedData(
                basis.betId(),
                basis.ticketId(),
                basis.accountId(),
                dividend.raceId(),
                dividend.poolId(),
                fromDividendVersion,
                toDividendVersion,
                oldPayout,
                newPayout,
                delta,
                BetAdjustmentReason.RESULT_RECTIFIED,
                occurredAt,
                resolveCurrency(dividend, basis.currency()),
                basis.payoutChannel(),
                basis.bettorFinality()
        );
        EventEnvelope<BetAdjustmentComputedData> envelope = new EventEnvelope<>(
                deterministicAdjustmentEventId(payload),
                EVENT_TYPE_BET_ADJUSTMENT_COMPUTED,
                "v1",
                occurredAt,
                dividend.poolId(),
                "settlement-service",
                payload
        );
        eventGateway.publishBetAdjustmentComputed(envelope);
    }

    private SettlementBet toSettlementBet(SettledBetBasis basis) {
        CanonicalSelectionRef selectionRef = selectionRef(
                basis.selectionMask1(),
                basis.selectionMask2(),
                basis.selectionMask3(),
                basis.selectionMask4()
        );
        return new SettlementBet(
                basis.betId(),
                basis.ticketId(),
                basis.accountId(),
                null,
                basis.poolId(),
                basis.selectionIndex(),
                basis.selectionKey(),
                selectionRef,
                scaleMoney(basis.stake()),
                basis.currency(),
                basis.payoutChannel(),
                basis.bettorFinality(),
                false,
                null,
                null
        );
    }

    private boolean isWalletRectifiable(SettledBetBasis basis) {
        if (FINALITY_RECTIFIABLE.equalsIgnoreCase(basis.bettorFinality())) {
            return true;
        }
        if (FINALITY_BETTOR_FINAL.equalsIgnoreCase(basis.bettorFinality())) {
            return false;
        }
        if (CHANNEL_WALLET_ACCOUNT.equalsIgnoreCase(basis.payoutChannel())) {
            return true;
        }
        if (CHANNEL_RETAIL_CASH.equalsIgnoreCase(basis.payoutChannel())) {
            return false;
        }
        // Transitional fallback for legacy rows persisted before explicit field promotion.
        return basis.accountId() != null && !basis.accountId().isBlank();
    }

    private String resolvePayoutChannel(String sourceChannel, String accountId) {
        if (sourceChannel != null && !sourceChannel.isBlank()) {
            String normalised = sourceChannel.trim().toUpperCase(Locale.ROOT);
            if (normalised.contains("RETAIL") || normalised.contains("CASH")) {
                return CHANNEL_RETAIL_CASH;
            }
            if (normalised.contains("ONLINE") || normalised.contains("MOBILE")
                    || normalised.contains("ACCOUNT") || normalised.contains("WALLET")) {
                return CHANNEL_WALLET_ACCOUNT;
            }
        }
        return (accountId != null && !accountId.isBlank()) ? CHANNEL_WALLET_ACCOUNT : CHANNEL_RETAIL_CASH;
    }

    private String resolveBettorFinality(String sourceChannel, String accountId) {
        return CHANNEL_WALLET_ACCOUNT.equals(resolvePayoutChannel(sourceChannel, accountId))
                ? FINALITY_RECTIFIABLE
                : FINALITY_BETTOR_FINAL;
    }

    private String resolveCurrency(DividendDeclaredData dividend, String fallbackCurrency) {
        if (dividend.currency() != null && !dividend.currency().isBlank()) {
            return dividend.currency();
        }
        return fallbackCurrency;
    }

    private String deterministicAdjustmentEventId(BetAdjustmentComputedData payload) {
        String id = payload.betId()
                + "|" + payload.poolId()
                + "|" + payload.fromDividendVersion()
                + "|" + payload.toDividendVersion();
        return UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private BigDecimal scaleMoney(BigDecimal value) {
        BigDecimal resolved = value == null ? BigDecimal.ZERO : value;
        return resolved.setScale(2, RoundingMode.HALF_UP);
    }

    private String settlementCorrelationId(SettlementBet bet) {
        if (bet.correlationId() != null && !bet.correlationId().isBlank()) {
            return bet.correlationId();
        }
        if (bet.ticketId() != null && !bet.ticketId().isBlank()) {
            return bet.ticketId();
        }
        return bet.poolId();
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
