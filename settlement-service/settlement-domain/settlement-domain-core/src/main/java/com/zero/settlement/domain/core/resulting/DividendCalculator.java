package com.zero.settlement.domain.core.resulting;

import com.zero.common.domain.SelectionIndexResolver;
import com.zero.common.domain.bets.BetTypeDefinition;
import com.zero.common.domain.bets.BetSelectionBitmapCodec;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.WinningSelectionKeyBuilder;
import com.zero.common.domain.events.race.RaceRunnerResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Domain service responsible for turning pool snapshots and winning selections
 * into a dividend declaration.
 */
public final class DividendCalculator {

    private static final String DEFAULT_ROUNDING = "WHOLE_DOLLAR_DOWN";
    private static final int DEFAULT_PLACE_SLOTS = 3;
    private final MinimumDividendPolicy minimumDividendPolicy;
    private final LocalCalculatedDividendPolicy localCalculatedDividendPolicy = new LocalCalculatedDividendPolicy();

    public DividendCalculator() {
        this(MinimumDividendPolicy.disabled());
    }

    public DividendCalculator(MinimumDividendPolicy minimumDividendPolicy) {
        this.minimumDividendPolicy = Objects.requireNonNull(minimumDividendPolicy, "minimumDividendPolicy");
    }

    public DividendDeclaration declare(DividendContext context) {
        Objects.requireNonNull(context, "context");

        BetPoolType poolType = parsePoolType(context.poolType());
        DividendPayout payout = isLocalCalculated(context) && locallyCalculatedPool(poolType)
                ? localCalculatedPayout(poolType, context)
                : switch (poolType) {
            case PLACE -> computePlaceDividends(context, poolType);
            case WIN -> computeWinDividends(context, poolType);
            case FORECAST -> computeForecastDividends(context, poolType);
            case PLACE_FORECAST -> computePlaceForecastDividends(context, poolType);
            case TIERCE -> computeTierceDividends(context, poolType);
            case TRIO -> computeTrioDividends(context, poolType);
            case QUARTET -> computeQuartetDividends(context, poolType);
            default -> computeDefaultDividends(context, poolType);
        };

        BigDecimal carryForward = payout.carryForward();
        Map<Integer, BigDecimal> dividends = payout.dividends();
        if (dividends.isEmpty() && carryForward.equals(BigDecimal.ZERO) && !payout.voidRefund()) {
            carryForward = context.netPool();
        }

        return new DividendDeclaration(
                context.poolId(),
                context.raceId(),
                context.declaredAt(),
                dividends,
                context.ruleVersion(),
                DEFAULT_ROUNDING,
                context.currency(),
                carryForward,
                carryForward.signum() > 0,
                payout.resultRows(),
                payout.poolOutcome(carryForward)
        );
    }

    private DividendPayout localCalculatedPayout(BetPoolType poolType, DividendContext context) {
        LocalCalculatedDividendPolicy.Payout payout = localCalculatedDividendPolicy.calculate(
                poolType,
                context.netPool(),
                context.selectionTotals(),
                context.placings(),
                minimumDividendPolicy
        );
        if ((poolType == BetPoolType.TIERCE || poolType == BetPoolType.TRIO || poolType == BetPoolType.QUARTET)
                && payout.dividends().isEmpty()
                && !payout.voidRefund()
                && payout.carryForward().signum() > 0) {
            return new DividendPayout(
                    payout.dividends(),
                    context.availableDividendPool(),
                    payout.voidRefund(),
                    payout.resultRows()
            );
        }
        return new DividendPayout(payout.dividends(), payout.carryForward(), payout.voidRefund(), payout.resultRows());
    }

    private boolean locallyCalculatedPool(BetPoolType poolType) {
        return poolType == BetPoolType.WIN
                || poolType == BetPoolType.PLACE
                || poolType == BetPoolType.FORECAST
                || poolType == BetPoolType.PLACE_FORECAST
                || poolType == BetPoolType.TIERCE
                || poolType == BetPoolType.TRIO
                || poolType == BetPoolType.QUARTET;
    }

    private DividendPayout computeWinDividends(DividendContext context, BetPoolType poolType) {
        List<String> winningKeys = WinningSelectionKeyBuilder.winningKeys(poolType, context.placings());
        if (winningKeys.isEmpty()) {
            return new DividendPayout(Map.of(), context.netPool());
        }
        return distributeShareAcrossCanonicalKeys(
                context.netPool(),
                winningKeys,
                context.selectionTotals(),
                poolType,
                winningKeys.size()
        );
    }

    private DividendPayout computePlaceDividends(DividendContext context, BetPoolType poolType) {
        Map<Integer, List<RaceRunnerResult>> groups = groupByPosition(context.placings());
        if (groups.isEmpty()) {
            return new DividendPayout(Map.of(), context.netPool());
        }
        List<Integer> sortedPositions = new ArrayList<>(groups.keySet());
        sortedPositions.sort(Integer::compareTo);
        int slots = Math.min(DEFAULT_PLACE_SLOTS, sortedPositions.size());

        Map<Integer, BigDecimal> dividends = new LinkedHashMap<>();
        BigDecimal carry = BigDecimal.ZERO;
        BigDecimal perSlotShare = safeDivide(context.netPool(), BigDecimal.valueOf(slots));

        for (int i = 0; i < slots; i++) {
            int position = sortedPositions.get(i);
            List<RaceRunnerResult> runners = groups.get(position);
            List<String> winningKeys = runners.stream()
                    .map(this::parseRunnerIndex)
                    .filter(OptionalInt::isPresent)
                    .map(OptionalInt::getAsInt)
                    .map(runner -> "PLACE:" + runner)
                    .toList();
            DividendPayout payout = distributeShareAcrossCanonicalKeys(perSlotShare, winningKeys, context.selectionTotals(), poolType);
            dividends.putAll(payout.dividends());
            carry = carry.add(payout.carryForward());
        }
        return new DividendPayout(dividends, carry);
    }

    private DividendPayout computeDefaultDividends(DividendContext context, BetPoolType poolType) {
        return computeWinDividends(context, BetPoolType.WIN);
    }

    private DividendPayout computeForecastDividends(DividendContext context, BetPoolType poolType) {
        List<String> winningKeys = WinningSelectionKeyBuilder.winningKeys(poolType, context.placings());
        if (winningKeys.isEmpty()) {
            return new DividendPayout(Map.of(), context.netPool());
        }
        return distributeShareAcrossCanonicalKeys(context.netPool(), winningKeys, context.selectionTotals(), poolType);
    }

    private DividendPayout computePlaceForecastDividends(DividendContext context, BetPoolType poolType) {
        List<String> winningKeys = WinningSelectionKeyBuilder.winningKeys(poolType, context.placings());
        if (winningKeys.isEmpty()) {
            return new DividendPayout(Map.of(), context.netPool());
        }

        BigDecimal perShare = safeDivide(context.netPool(), BigDecimal.valueOf(winningKeys.size()));
        BigDecimal carry = BigDecimal.ZERO;
        Map<Integer, BigDecimal> dividends = new LinkedHashMap<>();
        for (String winningKey : winningKeys) {
            DividendPayout payout = distributeShareAcrossCanonicalKeys(
                    perShare,
                    List.of(winningKey),
                    context.selectionTotals(),
                    poolType
            );
            dividends.putAll(payout.dividends());
            carry = carry.add(payout.carryForward());
        }
        return new DividendPayout(dividends, carry);
    }

    private DividendPayout computeTierceDividends(DividendContext context, BetPoolType poolType) {
        List<String> winningKeys = WinningSelectionKeyBuilder.winningKeys(poolType, context.placings());
        if (winningKeys.isEmpty()) {
            return new DividendPayout(Map.of(), context.netPool());
        }
        return distributeShareAcrossCanonicalKeys(context.netPool(), winningKeys, context.selectionTotals(), poolType);
    }

    private DividendPayout computeTrioDividends(DividendContext context, BetPoolType poolType) {
        List<String> winningKeys = WinningSelectionKeyBuilder.winningKeys(poolType, context.placings());
        if (winningKeys.isEmpty()) {
            return new DividendPayout(Map.of(), context.netPool());
        }
        return distributeShareAcrossCanonicalKeys(context.netPool(), winningKeys, context.selectionTotals(), poolType);
    }

    private DividendPayout computeQuartetDividends(DividendContext context, BetPoolType poolType) {
        List<String> winningKeys = WinningSelectionKeyBuilder.winningKeys(poolType, context.placings());
        if (winningKeys.isEmpty()) {
            return new DividendPayout(Map.of(), context.netPool());
        }
        return distributeShareAcrossCanonicalKeys(context.netPool(), winningKeys, context.selectionTotals(), poolType);
    }

    private DividendPayout distributeShareAcrossCanonicalKeys(BigDecimal share,
                                                              List<String> winningKeys,
                                                              Map<Integer, BigDecimal> selectionTotals,
                                                              BetPoolType poolType) {
        return distributeShareAcrossCanonicalKeys(share, winningKeys, selectionTotals, poolType, 1);
    }

    private DividendPayout distributeShareAcrossCanonicalKeys(BigDecimal share,
                                                              List<String> winningKeys,
                                                              Map<Integer, BigDecimal> selectionTotals,
                                                              BetPoolType poolType,
                                                              int deadHeatCount) {
        List<Set<Integer>> winningSelections = winningKeys.stream()
                .map(key -> winnerIndexes(poolType, key))
                .toList();
        return distributeShareAcrossSelectionIndexes(share, winningSelections, selectionTotals, poolType, deadHeatCount);
    }

    private DividendPayout distributeShare(BigDecimal share,
                                           List<RaceRunnerResult> winners,
                                           Map<Integer, BigDecimal> selectionTotals,
                                           BetPoolType poolType) {
        if (share == null || share.signum() <= 0) {
            return new DividendPayout(Map.of(), BigDecimal.ZERO);
        }
        if (winners == null || winners.isEmpty()) {
            return new DividendPayout(Map.of(), share);
        }

        List<Integer> selectionIndexes = winners.stream()
                .map(this::parseRunnerIndex)
                .filter(OptionalInt::isPresent)
                .map(OptionalInt::getAsInt)
                .toList();

        if (selectionIndexes.isEmpty()) {
            return new DividendPayout(Map.of(), share);
        }

        int deadHeatCount = selectionIndexes.size();
        BigDecimal totalUnits = selectionIndexes.stream()
                .map(selectionTotals::get)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalUnits.signum() <= 0) {
            return new DividendPayout(Map.of(), share);
        }

        BigDecimal effectiveUnits = totalUnits.multiply(BigDecimal.valueOf(deadHeatCount));
        if (effectiveUnits.signum() <= 0) {
            return new DividendPayout(Map.of(), share);
        }

        BigDecimal rawDividend = safeDivide(share, effectiveUnits);
        BigDecimal roundedDividend = roundDownToWholeDollar(rawDividend);
        BigDecimal declaredDividend = applyMinimumDividend(roundedDividend, rawDividend, poolType);

        Map<Integer, BigDecimal> dividends = selectionIndexes.stream()
                .collect(Collectors.toMap(
                        key -> key,
                        key -> declaredDividend,
                        (left, right) -> left,
                        LinkedHashMap::new
                ));
        return new DividendPayout(dividends, BigDecimal.ZERO);
    }

    private DividendPayout distributeShareAcrossSelectionIndexes(BigDecimal share,
                                                                 List<Set<Integer>> winningSelections,
                                                                 Map<Integer, BigDecimal> selectionTotals,
                                                                 BetPoolType poolType) {
        return distributeShareAcrossSelectionIndexes(share, winningSelections, selectionTotals, poolType, 1);
    }

    private DividendPayout distributeShareAcrossSelectionIndexes(BigDecimal share,
                                                                 List<Set<Integer>> winningSelections,
                                                                 Map<Integer, BigDecimal> selectionTotals,
                                                                 BetPoolType poolType,
                                                                 int deadHeatCount) {
        if (share == null || share.signum() <= 0) {
            return new DividendPayout(Map.of(), BigDecimal.ZERO);
        }
        if (winningSelections == null || winningSelections.isEmpty()) {
            return new DividendPayout(Map.of(), share);
        }

        BigDecimal totalUnits = BigDecimal.ZERO;
        for (Set<Integer> alternatives : winningSelections) {
            BigDecimal winningUnits = alternatives.stream()
                    .map(selectionTotals::get)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            totalUnits = totalUnits.add(winningUnits);
        }
        if (totalUnits.signum() <= 0) {
            return new DividendPayout(Map.of(), share);
        }

        BigDecimal effectiveUnits = totalUnits.multiply(BigDecimal.valueOf(Math.max(1, deadHeatCount)));
        BigDecimal rawDividend = safeDivide(share, effectiveUnits);
        BigDecimal roundedDividend = roundDownToWholeDollar(rawDividend);
        BigDecimal declaredDividend = applyMinimumDividend(roundedDividend, rawDividend, poolType);
        Map<Integer, BigDecimal> dividends = new LinkedHashMap<>();
        for (Set<Integer> alternatives : winningSelections) {
            for (Integer selectionIndex : alternatives) {
                if (selectionIndex != null && selectionIndex > 0 && selectionTotals.containsKey(selectionIndex)) {
                    dividends.put(selectionIndex, declaredDividend);
                }
            }
        }
        return new DividendPayout(dividends, BigDecimal.ZERO);
    }

    private BigDecimal applyMinimumDividend(BigDecimal roundedDividend, BigDecimal rawDividend, BetPoolType poolType) {
        if (roundedDividend == null) {
            return BigDecimal.ZERO;
        }
        if (rawDividend == null || rawDividend.signum() <= 0) {
            return roundedDividend;
        }
        if (!minimumDividendPolicy.appliesTo(poolType)) {
            return roundedDividend;
        }
        BigDecimal minimum = minimumDividendPolicy.amount();
        if (minimum.signum() <= 0) {
            return roundedDividend;
        }
        if (roundedDividend.compareTo(minimum) < 0) {
            return minimum;
        }
        return roundedDividend;
    }

    private BetPoolType parsePoolType(String poolType) {
        String normalized = poolType == null ? "" : poolType.trim().toUpperCase(Locale.ROOT);
        if ("TRO".equals(normalized) || "TRI".equals(normalized)) {
            return BetPoolType.TRIO;
        }
        if ("QTT".equals(normalized)) {
            return BetPoolType.QUARTET;
        }
        try {
            return BetPoolType.valueOf(normalized);
        } catch (IllegalArgumentException | NullPointerException ex) {
            return BetPoolType.WIN;
        }
    }

    private boolean isLocalCalculated(DividendContext context) {
        return context.ruleVersion() != null && context.ruleVersion().startsWith("LOCAL_CALCULATED");
    }

    private Map<Integer, List<RaceRunnerResult>> groupByPosition(List<RaceRunnerResult> placings) {
        return placings.stream()
                .filter(result -> result.position() != null)
                .collect(Collectors.groupingBy(RaceRunnerResult::position));
    }

    private OptionalInt parseRunnerIndex(RaceRunnerResult runner) {
        if (runner == null || runner.runnerNumber() == null) {
            return OptionalInt.empty();
        }
        try {
            return OptionalInt.of(Integer.parseInt(runner.runnerNumber()));
        } catch (NumberFormatException ex) {
            return OptionalInt.empty();
        }
    }

    private List<Integer> topFinishers(List<RaceRunnerResult> placings, int count) {
        return placings.stream()
                .filter(result -> result.position() != null && result.position() >= 1 && result.position() <= count)
                .sorted(java.util.Comparator.comparingInt(RaceRunnerResult::position))
                .map(this::parseRunnerIndex)
                .filter(OptionalInt::isPresent)
                .map(OptionalInt::getAsInt)
                .limit(count)
                .toList();
    }

    private Set<Integer> winnerIndexes(BetPoolType poolType, String canonicalSelectionKey) {
        Set<Integer> indexes = new LinkedHashSet<>();
        indexes.add(selectionKeyIndex(canonicalSelectionKey));

        String suffix = suffix(canonicalSelectionKey);
        if (suffix.chars().allMatch(Character::isDigit)) {
            indexes.add(Integer.parseInt(suffix));
        }

        String legacyDisplay = suffix.replace(',', '-');
        indexes.add(selectionKeyIndex(legacyDisplay));
        BetTypeDefinition legacyType = legacyType(poolType);
        if (legacyType != null) {
            indexes.add(encodedSelectionIndex(legacyType, SelectionFormat.SIMPLE, legacyDisplay));
            if (poolType == BetPoolType.FORECAST && legacyDisplay.contains("-")) {
                List<String> parts = List.of(legacyDisplay.split("-"));
                if (parts.size() == 2) {
                    indexes.add(encodedSelectionIndex(legacyType, SelectionFormat.SIMPLE, parts.get(1) + "-" + parts.get(0)));
                }
            }
        }
        return indexes.stream()
                .filter(index -> index > 0)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String suffix(String canonicalSelectionKey) {
        if (canonicalSelectionKey == null) {
            return "";
        }
        int separator = canonicalSelectionKey.indexOf(':');
        return separator >= 0 && separator < canonicalSelectionKey.length() - 1
                ? canonicalSelectionKey.substring(separator + 1)
                : canonicalSelectionKey;
    }

    private BetTypeDefinition legacyType(BetPoolType poolType) {
        return switch (poolType) {
            case FORECAST -> BetTypeDefinition.FCT;
            case PLACE_FORECAST -> BetTypeDefinition.PFT;
            case TIERCE -> BetTypeDefinition.TCE;
            case TRIO -> BetTypeDefinition.TRI;
            case QUARTET -> BetTypeDefinition.QTT;
            default -> null;
        };
    }

    private int selectionKeyIndex(String selectionKey) {
        return SelectionIndexResolver.resolveSelectionKey(selectionKey).orElse(-1);
    }

    private int encodedSelectionIndex(BetTypeDefinition type, SelectionFormat format, String display) {
        return SelectionIndexResolver.resolveFromMasks(
                BetSelectionBitmapCodec.encode(type, format, display),
                format
        ).orElse(-1);
    }

    private BigDecimal roundDownToWholeDollar(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value.setScale(0, RoundingMode.DOWN).setScale(2, RoundingMode.UNNECESSARY);
    }

    private BigDecimal safeDivide(BigDecimal numerator, BigDecimal denominator) {
        if (numerator == null || denominator == null || denominator.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return numerator.divide(denominator, 8, RoundingMode.HALF_UP);
    }

    public record DividendContext(String poolId,
                                  String raceId,
                                  String poolType,
                                  BigDecimal grossPool,
                                  BigDecimal netPool,
                                  BigDecimal incomingCarryForwardAmount,
                                  BigDecimal declaredAddedMoney,
                                  Map<Integer, BigDecimal> selectionTotals,
                                  List<RaceRunnerResult> placings,
                                  Instant declaredAt,
                                  String ruleVersion,
                                  String currency) {

        public DividendContext(String poolId,
                               String raceId,
                               String poolType,
                               BigDecimal grossPool,
                               BigDecimal netPool,
                               Map<Integer, BigDecimal> selectionTotals,
                               List<RaceRunnerResult> placings,
                               Instant declaredAt,
                               String ruleVersion,
                               String currency) {
            this(poolId, raceId, poolType, grossPool, netPool, BigDecimal.ZERO, BigDecimal.ZERO,
                    selectionTotals, placings, declaredAt, ruleVersion, currency);
        }

        public DividendContext {
            incomingCarryForwardAmount = incomingCarryForwardAmount == null ? BigDecimal.ZERO : incomingCarryForwardAmount;
            declaredAddedMoney = declaredAddedMoney == null ? BigDecimal.ZERO : declaredAddedMoney;
        }

        private BigDecimal availableDividendPool() {
            return netPool()
                    .add(incomingCarryForwardAmount())
                    .add(declaredAddedMoney());
        }
    }

    private record DividendPayout(Map<Integer, BigDecimal> dividends,
                                  BigDecimal carryForward,
                                  boolean voidRefund,
                                  List<DividendDeclarationLine> resultRows) {

        private DividendPayout(Map<Integer, BigDecimal> dividends,
                               BigDecimal carryForward) {
            this(dividends, carryForward, false, List.of());
        }

        private DividendPayout(Map<Integer, BigDecimal> dividends,
                               BigDecimal carryForward,
                               boolean voidRefund) {
            this(dividends, carryForward, voidRefund, List.of());
        }

        private static DividendPayout voidRefundOutcome() {
            return new DividendPayout(Map.of(), BigDecimal.ZERO, true, List.of());
        }

        private String poolOutcome(BigDecimal effectiveCarryForward) {
            if (voidRefund) {
                return "VOID_REFUND";
            }
            if (effectiveCarryForward != null && effectiveCarryForward.signum() > 0) {
                return "CARRY_FORWARD";
            }
            return dividends.isEmpty() ? "NO_DIVIDEND" : "PAYABLE";
        }
    }

    public record MinimumDividendPolicy(BigDecimal amount,
                                        Set<BetPoolType> applicablePoolTypes) {
        public MinimumDividendPolicy {
            amount = amount == null ? BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY) : amount;
            if (amount.signum() < 0) {
                throw new IllegalArgumentException("minimum dividend must be >= 0");
            }
            amount = amount.setScale(2, RoundingMode.HALF_UP);
            applicablePoolTypes = applicablePoolTypes == null ? Set.of() : Set.copyOf(applicablePoolTypes);
        }

        public static MinimumDividendPolicy disabled() {
            return new MinimumDividendPolicy(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY), Set.of());
        }

        public boolean appliesTo(BetPoolType poolType) {
            return amount.signum() > 0 && poolType != null && applicablePoolTypes.contains(poolType);
        }
    }
}
