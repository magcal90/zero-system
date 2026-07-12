package com.zero.settlement.domain.core;

import com.zero.common.domain.SelectionIndexResolver;
import com.zero.common.domain.bets.CanonicalSelectionRef;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.settlement.domain.core.fixture.local.LocalDividendFixture;
import com.zero.settlement.domain.core.fixture.local.LocalDividendFixtureLoader;
import com.zero.settlement.domain.core.resulting.DividendCalculator;
import com.zero.settlement.domain.core.resulting.DividendDeclaration;
import com.zero.settlement.domain.core.resulting.DividendDeclarationLine;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class LocalCalculatedTierceDividendTest {

    private static final Instant DECLARED_AT = Instant.parse("2026-07-11T00:00:00Z");
    private static final List<String> FIXTURES = List.of(
            "dividend/local/tierce/local-tierce-deadheat-first-two-backed.json",
            "dividend/local/tierce/local-tierce-deadheat-third-two-backed.json",
            "dividend/local/tierce/local-tierce-deadheat-second-three-backed.json",
            "dividend/local/tierce/local-tierce-deadheat-first-three-backed.json",
            "dividend/local/tierce/local-tierce-unbacked-winning-combo-carry-forward.json",
            "dividend/local/tierce/local-tierce-unbacked-winning-combo-carry-forward-with-additives.json"
    );

    @ParameterizedTest(name = "{0}")
    @MethodSource("fixtures")
    void validatesLocalCalculatedTierceBackedDeadHeatBehavior(LocalDividendFixture fixture) {
        LocalDividendFixture.Expected expected = fixture.expected();
        assertThat(fixture.poolType())
                .as("race=%s pool=%s fixture pool type", fixture.raceId(), fixture.poolId())
                .isEqualTo("TIERCE");

        BigDecimal grossPool = grossPool(fixture);
        BigDecimal refundAmount = refundAmount(fixture);
        BigDecimal netInvestment = grossPool.subtract(refundAmount).setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal takeout = netInvestment.multiply(fixture.takeoutRate()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal netPool = netInvestment.subtract(takeout).setScale(2, RoundingMode.UNNECESSARY);
        List<RaceRunnerResult> raceResult = raceResult(fixture);

        SoftAssertions softly = new SoftAssertions();
        assertMoney(softly, fixture, "ALL", "gross pool investment", expected.grossPool(), grossPool);
        assertMoney(softly, fixture, "ALL", "refund amount", expected.refundAmount(), refundAmount);
        assertMoney(softly, fixture, "ALL", "net investment", expected.netInvestment(), netInvestment);
        assertMoney(softly, fixture, "ALL", "commission/tax/takeout", expected.takeout(), takeout);
        assertMoney(softly, fixture, "ALL", "net pool", expected.netPool(), netPool);

        List<String> expectedSelections = expected.theoreticalWinningSelections().stream()
                .map(LocalDividendFixture.SelectionExpected::selectionKey)
                .toList();
        softly.assertThat(expected.winningSelections())
                .as("race=%s pool=%s fixture ordered winning selections", fixture.raceId(), fixture.poolId())
                .containsExactlyElementsOf(expectedSelections);

        DividendDeclaration declaration = new DividendCalculator().declare(new DividendCalculator.DividendContext(
                fixture.poolId(),
                fixture.raceId(),
                fixture.poolType(),
                grossPool,
                netPool,
                fixture.incomingCarryForwardAmount(),
                fixture.declaredAddedMoney(),
                selectionTotals(fixture),
                raceResult,
                DECLARED_AT,
                "LOCAL_CALCULATED_MVP",
                "SGD"
        ));

        softly.assertThat(declaration.poolOutcome())
                .as("race=%s pool=%s declaration pool outcome", fixture.raceId(), fixture.poolId())
                .isEqualTo(expected.poolOutcome());
        assertMoney(softly, fixture, "ALL", "carry forward amount", expected.carryForwardAmount(), declaration.carryForwardAmount());
        if (fixture.incomingCarryForwardAmount().signum() > 0 || fixture.declaredAddedMoney().signum() > 0) {
            BigDecimal availableDividendPool = netPool
                    .add(fixture.incomingCarryForwardAmount())
                    .add(fixture.declaredAddedMoney())
                    .setScale(2, RoundingMode.UNNECESSARY);
            BigDecimal doubleCommissionedIncoming = netPool
                    .add(fixture.incomingCarryForwardAmount()
                            .multiply(BigDecimal.ONE.subtract(fixture.takeoutRate()))
                            .setScale(2, RoundingMode.HALF_UP))
                    .add(fixture.declaredAddedMoney())
                    .setScale(2, RoundingMode.UNNECESSARY);
            BigDecimal commissionedGrossPlusAdditives = grossPool
                    .add(fixture.incomingCarryForwardAmount())
                    .add(fixture.declaredAddedMoney())
                    .multiply(BigDecimal.ONE.subtract(fixture.takeoutRate()))
                    .setScale(2, RoundingMode.HALF_UP);

            assertMoney(softly, fixture, "ALL", "available dividend pool", expected.carryForwardAmount(), availableDividendPool);
            softly.assertThat(declaration.carryForwardAmount())
                    .as("race=%s pool=%s incoming carry-forward and declared added money must not be commissioned again",
                            fixture.raceId(), fixture.poolId())
                    .isNotEqualByComparingTo(doubleCommissionedIncoming)
                    .isNotEqualByComparingTo(commissionedGrossPlusAdditives);
        }
        softly.assertThat(declaration.resultRows().stream().map(DividendDeclarationLine::selectionKey).toList())
                .as("race=%s pool=%s declaration result rows", fixture.raceId(), fixture.poolId())
                .containsExactlyElementsOf(expected.winningSelections());
        assertValidTierceDeclarationKeys(softly, fixture, expected, declaration);
        List<LocalDividendFixture.SelectionExpected> payableExpectedSelections = expected.theoreticalWinningSelections().stream()
                .filter(selection -> "PAYABLE".equals(selection.resultStatus()))
                .toList();
        softly.assertThat(declaration.dividends().keySet())
                .as("race=%s pool=%s payable dividend map keys", fixture.raceId(), fixture.poolId())
                .containsExactlyInAnyOrderElementsOf(payableExpectedSelections.stream()
                        .map(selection -> selectionIndex(selection.selectionKey()))
                        .toList());
        if ("CARRY_FORWARD".equals(expected.poolOutcome())) {
            softly.assertThat(declaration.dividends())
                    .as("race=%s pool=%s carry-forward payable map must be empty", fixture.raceId(), fixture.poolId())
                    .isEmpty();
        }
        if (fixture.name().equals("local-tierce-deadheat-first-three-backed")) {
            softly.assertThat(declaration.resultRows())
                    .as("race=%s pool=%s triple first-place dead heat result rows", fixture.raceId(), fixture.poolId())
                    .hasSize(6);
        }
        BigDecimal finalAllocationTotal = declaration.resultRows().stream()
                .map(DividendDeclarationLine::finalPayoutAllocationWeight)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal expectedFinalAllocationTotal = "CARRY_FORWARD".equals(expected.poolOutcome())
                ? BigDecimal.ZERO
                : BigDecimal.ONE;
        softly.assertThat(finalAllocationTotal.subtract(expectedFinalAllocationTotal).abs())
                .as("race=%s pool=%s final payout allocation total expected=%s actual=%s",
                        fixture.raceId(), fixture.poolId(), expectedFinalAllocationTotal, finalAllocationTotal)
                .isLessThanOrEqualTo(new BigDecimal("0.00000005"));

        for (LocalDividendFixture.SelectionExpected selection : expected.theoreticalWinningSelections()) {
            DividendDeclarationLine resultRow = declarationLine(declaration, selection.selectionKey());
            softly.assertThat(resultRow)
                    .as("race=%s pool=%s selection=%s declaration result row",
                            fixture.raceId(), fixture.poolId(), selection.selectionKey())
                    .isNotNull();
            if (resultRow != null) {
                softly.assertThat(resultRow.status())
                        .as("race=%s pool=%s selection=%s declaration result status",
                                fixture.raceId(), fixture.poolId(), selection.selectionKey())
                        .isEqualTo(selection.resultStatus());
                assertMoney(softly, fixture, selection.selectionKey(), "declaration theoretical allocation weight",
                        selection.theoreticalAllocationWeight(), resultRow.theoreticalAllocationWeight());
                assertMoney(softly, fixture, selection.selectionKey(), "declaration final payout allocation weight",
                        selection.finalPayoutAllocationWeight(), resultRow.finalPayoutAllocationWeight());
                assertMoney(softly, fixture, selection.selectionKey(), "declaration winning units",
                        selection.winningUnits(), resultRow.winningUnits());
                assertMoney(softly, fixture, selection.selectionKey(), "declaration raw dividend",
                        selection.rawDividend(), resultRow.rawDividend());
                assertMoney(softly, fixture, selection.selectionKey(), "declaration declared dividend",
                        selection.declaredDividend(), resultRow.declaredDividend());
                assertMoney(softly, fixture, selection.selectionKey(), "declaration dividend payable",
                        selection.dividendPayable(), resultRow.dividendPayable());
                assertMoney(softly, fixture, selection.selectionKey(), "declaration fraction/surplus",
                        selection.fraction(), resultRow.fraction());
                assertMoney(softly, fixture, selection.selectionKey(), "declaration subsidy/top-up",
                        selection.subsidyTopUp(), resultRow.subsidyTopUp());
            }

            BigDecimal actualWinningUnits = winningUnits(fixture, selection.selectionKey());
            assertMoney(softly, fixture, selection.selectionKey(), "winning units", selection.winningUnits(), actualWinningUnits);

            BigDecimal actualDeclaredDividend = declaration.dividends()
                    .getOrDefault(selectionIndex(selection.selectionKey()), BigDecimal.ZERO)
                    .setScale(2, RoundingMode.UNNECESSARY);
            assertMoney(softly, fixture, selection.selectionKey(), "payable map declared dividend",
                    selection.declaredDividend(), actualDeclaredDividend);
        }

        SettlementComputation computation = new SettlementCalculator().settle(
                settlementBets(fixture),
                Map.of(),
                productionSelectionRefDividends(expected.theoreticalWinningSelections(), declaration),
                DECLARED_AT
        );
        assertMoney(softly, fixture, "ALL", "settlement total", expected.settlementTotal(), computation.totalPayout());

        softly.assertAll();
    }

    @Test
    void keepsTierceOrderedSelectionKeysDistinct() {
        int ordered123 = selectionIndex("TIERCE:1-2-3");
        int ordered213 = selectionIndex("TIERCE:2-1-3");

        assertThat(ordered123)
                .as("TCE must preserve order and not canonicalise like FCT")
                .isNotEqualTo(ordered213);
    }

    @Test
    void generatesTripleFirstDeadHeatPermutationsForAnyRunnerNumbers() {
        List<String> expectedSelections = List.of(
                "TIERCE:5-7-9",
                "TIERCE:5-9-7",
                "TIERCE:7-5-9",
                "TIERCE:7-9-5",
                "TIERCE:9-5-7",
                "TIERCE:9-7-5"
        );
        Map<Integer, BigDecimal> selectionTotals = new LinkedHashMap<>();
        for (String selectionKey : expectedSelections) {
            selectionTotals.put(selectionIndex(selectionKey), new BigDecimal("10.00"));
        }

        DividendDeclaration declaration = new DividendCalculator().declare(new DividendCalculator.DividendContext(
                "pool-local-tierce-deadheat-first-three-nonsequential",
                "race-local-tierce-deadheat-first-three-nonsequential",
                "TIERCE",
                new BigDecimal("600.00"),
                new BigDecimal("600.00"),
                selectionTotals,
                List.of(
                        new RaceRunnerResult(1, "5", false),
                        new RaceRunnerResult(1, "7", false),
                        new RaceRunnerResult(1, "9", false)
                ),
                DECLARED_AT,
                "LOCAL_CALCULATED_MVP",
                "SGD"
        ));

        assertThat(declaration.resultRows().stream().map(DividendDeclarationLine::selectionKey).toList())
                .as("TCE triple first-place dead heat should generate generic ordered permutations")
                .containsExactlyElementsOf(expectedSelections);
        assertThat(declaration.resultRows().stream().map(DividendDeclarationLine::selectionKey).toList())
                .as("TCE generated keys must not repeat a runner")
                .allMatch(this::hasNoDuplicateRunners);
    }

    static Stream<LocalDividendFixture> fixtures() {
        return FIXTURES.stream().map(LocalDividendFixtureLoader::load);
    }

    private BigDecimal grossPool(LocalDividendFixture fixture) {
        return fixture.bets().stream()
                .map(LocalDividendFixture.Bet::units)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.UNNECESSARY);
    }

    private BigDecimal refundAmount(LocalDividendFixture fixture) {
        return fixture.bets().stream()
                .filter(LocalDividendFixture.Bet::refunded)
                .map(LocalDividendFixture.Bet::units)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.UNNECESSARY);
    }

    private BigDecimal winningUnits(LocalDividendFixture fixture, String selectionKey) {
        int expectedSelectionIndex = selectionIndex(selectionKey);
        return fixture.bets().stream()
                .filter(bet -> !bet.refunded())
                .filter(bet -> selectionIndex(bet.selectionKey()) == expectedSelectionIndex)
                .map(LocalDividendFixture.Bet::units)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.UNNECESSARY);
    }

    private Map<Integer, BigDecimal> selectionTotals(LocalDividendFixture fixture) {
        Map<Integer, BigDecimal> totals = new LinkedHashMap<>();
        for (LocalDividendFixture.Bet bet : fixture.bets()) {
            if (!bet.refunded()) {
                totals.merge(selectionIndex(bet.selectionKey()), bet.units(), BigDecimal::add);
            }
        }
        return totals;
    }

    private List<RaceRunnerResult> raceResult(LocalDividendFixture fixture) {
        return fixture.raceResult().stream()
                .map(placing -> new RaceRunnerResult(placing.position(), placing.runnerNumber(), false))
                .toList();
    }

    private List<SettlementBet> settlementBets(LocalDividendFixture fixture) {
        return fixture.bets().stream()
                .filter(bet -> !bet.refunded())
                .map(bet -> new SettlementBet(
                        bet.betId(),
                        "ticket-" + fixture.raceId(),
                        "account-local",
                        null,
                        fixture.poolId(),
                        selectionIndex(bet.selectionKey()),
                        bet.selectionKey(),
                        selectionRef(bet.selectionKey()),
                        bet.units(),
                        "SGD",
                        "WALLET_ACCOUNT",
                        "RECTIFIABLE",
                        false,
                        null,
                        null
                ))
                .toList();
    }

    private Map<CanonicalSelectionRef, BigDecimal> productionSelectionRefDividends(
            List<LocalDividendFixture.SelectionExpected> selections,
            DividendDeclaration declaration) {
        Map<CanonicalSelectionRef, BigDecimal> dividends = new LinkedHashMap<>();
        for (LocalDividendFixture.SelectionExpected selection : selections) {
            BigDecimal dividend = declaration.dividends().get(selectionIndex(selection.selectionKey()));
            if (dividend != null) {
                dividends.put(selectionRef(selection.selectionKey()), dividend);
            }
        }
        return dividends;
    }

    private DividendDeclarationLine declarationLine(DividendDeclaration declaration, String selectionKey) {
        return declaration.resultRows().stream()
                .filter(row -> selectionKey.equals(row.selectionKey()))
                .findFirst()
                .orElse(null);
    }

    private int selectionIndex(String selectionKey) {
        OptionalInt selectionIndex = SelectionIndexResolver.resolveSelectionKey(selectionKey);
        if (selectionIndex.isEmpty()) {
            throw new IllegalArgumentException("Unable to resolve selection key " + selectionKey);
        }
        return selectionIndex.getAsInt();
    }

    private CanonicalSelectionRef selectionRef(String selectionKey) {
        return CanonicalSelectionRef.fromSelectionKey(selectionKey)
                .orElseThrow(() -> new IllegalArgumentException("Unable to resolve selection ref " + selectionKey));
    }

    private void assertValidTierceDeclarationKeys(SoftAssertions softly,
                                                  LocalDividendFixture fixture,
                                                  LocalDividendFixture.Expected expected,
                                                  DividendDeclaration declaration) {
        List<String> resultRowKeys = declaration.resultRows().stream()
                .map(DividendDeclarationLine::selectionKey)
                .toList();
        List<String> expectedDividendKeys = expected.theoreticalWinningSelections().stream()
                .map(LocalDividendFixture.SelectionExpected::selectionKey)
                .toList();

        softly.assertThat(resultRowKeys)
                .as("race=%s pool=%s TCE result rows must have exactly 3 distinct ordered runners",
                        fixture.raceId(), fixture.poolId())
                .allSatisfy(this::assertValidOrderedTierceKey);
        softly.assertThat(resultRowKeys)
                .as("race=%s pool=%s invalid duplicate-runner TCE rows must not exist", fixture.raceId(), fixture.poolId())
                .doesNotContainAnyElementsOf(invalidDuplicateRunnerKeys(fixture));

        for (Integer dividendKey : declaration.dividends().keySet()) {
            List<String> matchingExpectedKeys = expectedDividendKeys.stream()
                    .filter(selectionKey -> selectionIndex(selectionKey) == dividendKey)
                    .toList();
            softly.assertThat(matchingExpectedKeys)
                    .as("race=%s pool=%s dividend key=%s must map to exactly one ordered TCE selection key",
                            fixture.raceId(), fixture.poolId(), dividendKey)
                    .hasSize(1);
            matchingExpectedKeys.forEach(this::assertValidOrderedTierceKey);
        }

        softly.assertThat(declaration.dividends().keySet())
                .as("race=%s pool=%s duplicate-runner TCE payable map keys must not be generated", fixture.raceId(), fixture.poolId())
                .doesNotContainAnyElementsOf(invalidDuplicateRunnerKeys(fixture).stream()
                        .map(this::selectionIndex)
                        .toList());

        for (int i = 0; i < resultRowKeys.size(); i++) {
            for (int j = i + 1; j < resultRowKeys.size(); j++) {
                String left = resultRowKeys.get(i);
                String right = resultRowKeys.get(j);
                if (sameRunnerSet(left, right) && !left.equals(right)) {
                    softly.assertThat(selectionIndex(left))
                            .as("race=%s pool=%s TCE ordered keys must not be unordered-canonicalised: %s vs %s",
                                    fixture.raceId(), fixture.poolId(), left, right)
                            .isNotEqualTo(selectionIndex(right));
                }
            }
        }
    }

    private void assertValidOrderedTierceKey(String selectionKey) {
        List<String> runners = tierceRunners(selectionKey);
        assertThat(runners)
                .as("TCE key=%s should have exactly 3 runner numbers", selectionKey)
                .hasSize(3);
        assertThat(new HashSet<>(runners))
                .as("TCE key=%s should have 3 distinct runner numbers", selectionKey)
                .hasSize(3);
        assertThat(selectionRef(selectionKey).ordered())
                .as("TCE key=%s should preserve ordered selection identity", selectionKey)
                .isTrue();
    }

    private boolean hasNoDuplicateRunners(String selectionKey) {
        List<String> runners = tierceRunners(selectionKey);
        Set<String> unique = new HashSet<>(runners);
        return unique.size() == runners.size();
    }

    private boolean sameRunnerSet(String left, String right) {
        return new HashSet<>(tierceRunners(left)).equals(new HashSet<>(tierceRunners(right)));
    }

    private List<String> tierceRunners(String selectionKey) {
        return List.of(selectionKey.substring(selectionKey.indexOf(':') + 1).split("-"));
    }

    private List<String> invalidDuplicateRunnerKeys(LocalDividendFixture fixture) {
        List<String> runners = fixture.raceResult().stream()
                .map(LocalDividendFixture.Placing::runnerNumber)
                .distinct()
                .toList();
        return runners.stream()
                .flatMap(first -> runners.stream()
                        .flatMap(second -> runners.stream()
                                .map(third -> "TIERCE:" + first + "-" + second + "-" + third)))
                .filter(key -> !hasNoDuplicateRunners(key))
                .toList();
    }

    private void assertMoney(SoftAssertions softly,
                             LocalDividendFixture fixture,
                             String selectionKey,
                             String field,
                             BigDecimal expected,
                             BigDecimal actual) {
        softly.assertThat(actual)
                .as("race=%s pool=%s selection=%s field=%s expected=%s actual=%s",
                        fixture.raceId(), fixture.poolId(), selectionKey, field, expected, actual)
                .isEqualByComparingTo(expected);
    }
}
