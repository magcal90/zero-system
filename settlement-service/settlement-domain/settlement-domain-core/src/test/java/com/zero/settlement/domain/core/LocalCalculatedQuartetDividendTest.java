package com.zero.settlement.domain.core;

import com.zero.common.domain.SelectionIndexResolver;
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

class LocalCalculatedQuartetDividendTest {

    private static final Instant DECLARED_AT = Instant.parse("2026-07-12T00:00:00Z");
    private static final List<String> FIXTURES = List.of(
            "dividend/local/quartet/local-quartet-simple-backed.json",
            "dividend/local/quartet/local-quartet-ordered-key-preserved.json",
            "dividend/local/quartet/local-quartet-unbacked-winning-combo-carry-forward-with-additives.json",
            "dividend/local/quartet/local-quartet-deadheat-first-two-backed.json",
            "dividend/local/quartet/local-quartet-deadheat-first-three-backed.json",
            "dividend/local/quartet/local-quartet-deadheat-second-three-backed.json",
            "dividend/local/quartet/local-quartet-deadheat-third-three-backed.json",
            "dividend/local/quartet/local-quartet-deadheat-fourth-three-backed.json",
            "dividend/local/quartet/local-quartet-deadheat-first-two-all-unbacked-carry-forward.json",
            "dividend/local/quartet/local-quartet-deadheat-first-three-all-unbacked-carry-forward.json"
    );

    @ParameterizedTest(name = "{0}")
    @MethodSource("fixtures")
    void validatesLocalCalculatedQuartetPayableAndCarryForward(LocalDividendFixture fixture) {
        LocalDividendFixture.Expected expected = fixture.expected();
        assertThat(fixture.poolType())
                .as("race=%s pool=%s fixture pool type", fixture.raceId(), fixture.poolId())
                .isEqualTo("QUARTET");

        BigDecimal grossPool = grossPool(fixture);
        BigDecimal refundAmount = refundAmount(fixture);
        BigDecimal netInvestment = grossPool.subtract(refundAmount).setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal takeout = netInvestment.multiply(fixture.takeoutRate()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal netPool = netInvestment.subtract(takeout).setScale(2, RoundingMode.UNNECESSARY);

        DividendDeclaration declaration = new DividendCalculator().declare(new DividendCalculator.DividendContext(
                fixture.poolId(),
                fixture.raceId(),
                fixture.poolType(),
                grossPool,
                netPool,
                fixture.incomingCarryForwardAmount(),
                fixture.declaredAddedMoney(),
                selectionTotals(fixture),
                raceResult(fixture),
                DECLARED_AT,
                "LOCAL_CALCULATED_MVP",
                "SGD"
        ));

        SoftAssertions softly = new SoftAssertions();
        assertMoney(softly, fixture, "ALL", "gross pool investment", expected.grossPool(), grossPool);
        assertMoney(softly, fixture, "ALL", "refund amount", expected.refundAmount(), refundAmount);
        assertMoney(softly, fixture, "ALL", "net investment", expected.netInvestment(), netInvestment);
        assertMoney(softly, fixture, "ALL", "commission/tax/takeout", expected.takeout(), takeout);
        assertMoney(softly, fixture, "ALL", "net pool", expected.netPool(), netPool);
        assertMoney(softly, fixture, "ALL", "carry forward amount", expected.carryForwardAmount(), declaration.carryForwardAmount());

        softly.assertThat(declaration.poolOutcome())
                .as("race=%s pool=%s declaration pool outcome", fixture.raceId(), fixture.poolId())
                .isEqualTo(expected.poolOutcome());
        softly.assertThat(declaration.resultRows().stream().map(DividendDeclarationLine::selectionKey).toList())
                .as("race=%s pool=%s declaration result rows", fixture.raceId(), fixture.poolId())
                .containsExactlyElementsOf(expected.winningSelections());
        List<String> resultRowKeys = declaration.resultRows().stream().map(DividendDeclarationLine::selectionKey).toList();
        softly.assertThat(resultRowKeys)
                .as("race=%s pool=%s QUARTET result rows must have exactly 4 distinct ordered runners",
                        fixture.raceId(), fixture.poolId())
                .allSatisfy(this::assertValidOrderedQuartetKey);

        for (LocalDividendFixture.SelectionExpected selection : expected.theoreticalWinningSelections()) {
            DividendDeclarationLine row = declarationLine(declaration, selection.selectionKey());
            softly.assertThat(row)
                    .as("race=%s pool=%s selection=%s declaration result row",
                            fixture.raceId(), fixture.poolId(), selection.selectionKey())
                    .isNotNull();
            if (row == null) {
                continue;
            }
            softly.assertThat(row.status())
                    .as("race=%s pool=%s selection=%s status", fixture.raceId(), fixture.poolId(), selection.selectionKey())
                    .isEqualTo(selection.resultStatus());
            assertMoney(softly, fixture, selection.selectionKey(), "theoretical allocation weight",
                    selection.theoreticalAllocationWeight(), row.theoreticalAllocationWeight());
            assertMoney(softly, fixture, selection.selectionKey(), "final payout allocation weight",
                    selection.finalPayoutAllocationWeight(), row.finalPayoutAllocationWeight());
            assertMoney(softly, fixture, selection.selectionKey(), "winning units",
                    selection.winningUnits(), row.winningUnits());
            assertMoney(softly, fixture, selection.selectionKey(), "raw dividend",
                    selection.rawDividend(), row.rawDividend());
            assertMoney(softly, fixture, selection.selectionKey(), "declared dividend",
                    selection.declaredDividend(), row.declaredDividend());
            assertMoney(softly, fixture, selection.selectionKey(), "dividend payable",
                    selection.dividendPayable(), row.dividendPayable());
            assertMoney(softly, fixture, selection.selectionKey(), "fraction/surplus",
                    selection.fraction(), row.fraction());
            assertMoney(softly, fixture, selection.selectionKey(), "subsidy/top-up",
                    selection.subsidyTopUp(), row.subsidyTopUp());
        }

        int winningIndex = selectionIndex("QUARTET:1-2-3-4");
        int reversedIndex = selectionIndex("QUARTET:4-3-2-1");
        softly.assertThat(reversedIndex)
                .as("race=%s pool=%s reversed QUARTET input must stay distinct", fixture.raceId(), fixture.poolId())
                .isNotEqualTo(winningIndex);
        if ("PAYABLE".equals(expected.poolOutcome())) {
            List<Integer> expectedPayableIndexes = expected.theoreticalWinningSelections().stream()
                    .filter(selection -> "PAYABLE".equals(selection.resultStatus()))
                    .map(selection -> selectionIndex(selection.selectionKey()))
                    .toList();
            softly.assertThat(declaration.dividends())
                    .as("race=%s pool=%s payable map must use ordered QUARTET keys only", fixture.raceId(), fixture.poolId())
                    .containsOnlyKeys(expectedPayableIndexes.toArray(Integer[]::new));
            for (LocalDividendFixture.SelectionExpected selection : expected.theoreticalWinningSelections()) {
                if ("PAYABLE".equals(selection.resultStatus())) {
                    assertMoney(softly, fixture, selection.selectionKey(), "payable map declared dividend",
                            selection.declaredDividend(),
                            declaration.dividends().get(selectionIndex(selection.selectionKey())));
                }
            }
        }

        if ("CARRY_FORWARD".equals(expected.poolOutcome())) {
            softly.assertThat(declaration.dividends())
                    .as("race=%s pool=%s carry-forward payable map must be empty", fixture.raceId(), fixture.poolId())
                    .isEmpty();
            BigDecimal availableDividendPool = netPool
                    .add(fixture.incomingCarryForwardAmount())
                    .add(fixture.declaredAddedMoney())
                    .setScale(2, RoundingMode.UNNECESSARY);
            assertMoney(softly, fixture, "ALL", "available dividend pool", expected.carryForwardAmount(), availableDividendPool);
            if (fixture.incomingCarryForwardAmount().signum() > 0 || fixture.declaredAddedMoney().signum() > 0) {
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

                softly.assertThat(declaration.carryForwardAmount())
                        .as("race=%s pool=%s incoming carry-forward and declared added money must not be commissioned again",
                                fixture.raceId(), fixture.poolId())
                        .isNotEqualByComparingTo(doubleCommissionedIncoming)
                        .isNotEqualByComparingTo(commissionedGrossPlusAdditives);
            }
        }

        softly.assertAll();
    }

    @Test
    void acceptsQttPoolTypeAliasAsLocalCalculatedQuartet() {
        DividendDeclaration declaration = new DividendCalculator().declare(new DividendCalculator.DividendContext(
                "pool-local-qtt-alias",
                "race-local-qtt-alias",
                "QTT",
                new BigDecimal("1000.00"),
                new BigDecimal("880.00"),
                Map.of(selectionIndex("QUARTET:1-2-3-4"), new BigDecimal("44.00")),
                List.of(
                        new RaceRunnerResult(1, "1", false),
                        new RaceRunnerResult(2, "2", false),
                        new RaceRunnerResult(3, "3", false),
                        new RaceRunnerResult(4, "4", false)
                ),
                DECLARED_AT,
                "LOCAL_CALCULATED_MVP",
                "SGD"
        ));

        assertThat(declaration.resultRows().stream().map(DividendDeclarationLine::selectionKey).toList())
                .containsExactly("QUARTET:1-2-3-4");
        assertThat(declaration.dividends()).containsOnlyKeys(selectionIndex("QUARTET:1-2-3-4"));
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

    private void assertValidOrderedQuartetKey(String selectionKey) {
        List<String> runners = quartetRunners(selectionKey);
        assertThat(runners)
                .as("QTT key=%s should have exactly 4 runner numbers", selectionKey)
                .hasSize(4);
        assertThat(new HashSet<>(runners))
                .as("QTT key=%s should have 4 distinct runner numbers", selectionKey)
                .hasSize(4);
        for (String otherKey : orderedPermutations(runners)) {
            if (!otherKey.equals(selectionKey)) {
                assertThat(selectionIndex(otherKey))
                        .as("QTT key=%s should preserve ordered identity versus %s", selectionKey, otherKey)
                        .isNotEqualTo(selectionIndex(selectionKey));
            }
        }
    }

    private List<String> quartetRunners(String selectionKey) {
        return List.of(selectionKey.substring(selectionKey.indexOf(':') + 1).split("-"));
    }

    private Set<String> orderedPermutations(List<String> runners) {
        Set<String> keys = new HashSet<>();
        for (String first : runners) {
            for (String second : runners) {
                for (String third : runners) {
                    for (String fourth : runners) {
                        if (new HashSet<>(List.of(first, second, third, fourth)).size() == 4) {
                            keys.add("QUARTET:" + first + "-" + second + "-" + third + "-" + fourth);
                        }
                    }
                }
            }
        }
        return keys;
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
