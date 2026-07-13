package com.zero.settlement.domain.core;

import com.zero.common.domain.SelectionIndexResolver;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.CanonicalSelectionRef;
import com.zero.common.domain.bets.WinningSelectionKeyBuilder;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.settlement.domain.core.fixture.local.LocalDividendFixture;
import com.zero.settlement.domain.core.fixture.local.LocalDividendFixtureLoader;
import com.zero.settlement.domain.core.resulting.DividendCalculator;
import com.zero.settlement.domain.core.resulting.DividendDeclaration;
import com.zero.settlement.domain.core.resulting.DividendDeclarationLine;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class LocalCalculatedUnbackedDividendTest {

    private static final Instant DECLARED_AT = Instant.parse("2026-07-11T00:00:00Z");
    private static final List<String> FIXTURES = List.of(
            "dividend/local/unbacked/local-win-unbacked-first-fallback-second.json",
            "dividend/local/unbacked/local-win-unbacked-first-second-fallback-third.json",
            "dividend/local/unbacked/local-win-all-fallback-unbacked-void-refund.json",
            "dividend/local/unbacked/local-place-one-winning-selection-unbacked.json",
            "dividend/local/unbacked/local-place-all-winning-selections-unbacked-void-refund.json",
            "dividend/local/unbacked/local-place-forecast-one-winning-combo-unbacked.json",
            "dividend/local/unbacked/local-place-forecast-two-winning-combos-unbacked.json",
            "dividend/local/unbacked/local-place-forecast-all-winning-combos-unbacked-void-refund.json",
            "dividend/local/unbacked/local-forecast-winning-combo-unbacked-fallback-1st-3rd.json"
    );

    @ParameterizedTest(name = "{0}")
    @MethodSource("fixtures")
    void resolvesUnbackedWinningSelectionsBeforeLocalDividendCalculation(LocalDividendFixture fixture) {
        LocalDividendFixture.Expected expected = fixture.expected();
        assertThat(fixture.product())
                .as("race=%s pool=%s product should match pool type", fixture.raceId(), fixture.poolId())
                .isEqualTo(fixture.poolType());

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

        List<String> expectedDisplayedSelections = expected.theoreticalWinningSelections().stream()
                .map(LocalDividendFixture.SelectionExpected::selectionKey)
                .toList();
        softly.assertThat(expected.winningSelections())
                .as("race=%s pool=%s displayed theoretical/fallback selections", fixture.raceId(), fixture.poolId())
                .containsExactlyElementsOf(expectedDisplayedSelections);

        List<String> currentlyDerivedWinningSelections = WinningSelectionKeyBuilder.winningKeys(
                BetPoolType.valueOf(fixture.poolType()),
                raceResult
        );
        if (!fixture.poolType().equals("WIN") && !fixture.poolType().equals("FORECAST")) {
            softly.assertThat(currentlyDerivedWinningSelections)
                    .as("race=%s pool=%s theoretical winning selections", fixture.raceId(), fixture.poolId())
                    .containsExactlyElementsOf(expected.winningSelections());
        }

        DividendDeclaration declaration = new DividendCalculator().declare(new DividendCalculator.DividendContext(
                fixture.poolId(),
                fixture.raceId(),
                fixture.poolType(),
                grossPool,
                netPool,
                selectionTotals(fixture),
                raceResult,
                DECLARED_AT,
                "LOCAL_CALCULATED_MVP",
                "SGD"
        ));

        softly.assertThat(declaration.resultRows().stream().map(DividendDeclarationLine::selectionKey).toList())
                .as("race=%s pool=%s declaration result rows", fixture.raceId(), fixture.poolId())
                .containsExactlyElementsOf(expectedDisplayedSelections);
        softly.assertThat(declaration.poolOutcome())
                .as("race=%s pool=%s declaration pool outcome", fixture.raceId(), fixture.poolId())
                .isEqualTo(expected.poolOutcome());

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

            if (selection.resultStatus().equals("UNBACKED")) {
                assertMoney(softly, fixture, selection.selectionKey(), "unbacked final payout allocation weight",
                        BigDecimal.ZERO.setScale(8, RoundingMode.UNNECESSARY), selection.finalPayoutAllocationWeight());
                assertMoney(softly, fixture, selection.selectionKey(), "unbacked declared dividend",
                        BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY), selection.declaredDividend());
                assertMoney(softly, fixture, selection.selectionKey(), "unbacked dividend payable",
                        BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY), selection.dividendPayable());
            } else {
                softly.assertThat(selection.resultStatus())
                        .as("race=%s pool=%s selection=%s result status", fixture.raceId(), fixture.poolId(), selection.selectionKey())
                        .isEqualTo("PAYABLE");
            }

            BigDecimal actualDeclaredDividend = declaration.dividends()
                    .getOrDefault(selectionIndex(selection.selectionKey()), BigDecimal.ZERO)
                    .setScale(2, RoundingMode.UNNECESSARY);
            assertMoney(softly, fixture, selection.selectionKey(), "declared dividend", selection.declaredDividend(), actualDeclaredDividend);

            BigDecimal actualPayable = actualDeclaredDividend.multiply(actualWinningUnits).setScale(2, RoundingMode.UNNECESSARY);
            assertMoney(softly, fixture, selection.selectionKey(), "dividend payable", selection.dividendPayable(), actualPayable);

            BigDecimal actualSubsidyTopUp = actualPayable.subtract(selection.allocatedNetPool())
                    .max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.UNNECESSARY);
            assertMoney(softly, fixture, selection.selectionKey(), "subsidy/top-up", selection.subsidyTopUp(), actualSubsidyTopUp);
        }

        SettlementComputation computation = new SettlementCalculator().settle(
                settlementBets(fixture),
                Map.of(),
                productionSelectionRefDividends(expected.theoreticalWinningSelections(), declaration),
                DECLARED_AT
        );
        assertMoney(softly, fixture, "ALL", "settlement total", expected.settlementTotal(), computation.totalPayout());

        if (expected.poolOutcome().equals("VOID_REFUND")) {
            softly.assertThat(declaration.dividends())
                    .as("race=%s pool=%s void/refund pool should not declare payable dividends", fixture.raceId(), fixture.poolId())
                    .isEmpty();
            softly.assertThat(declaration.carryForward())
                    .as("race=%s pool=%s local void/refund should not be represented as carry-forward", fixture.raceId(), fixture.poolId())
                    .isFalse();
            softly.assertThat(declaration.poolOutcome())
                    .as("race=%s pool=%s local void/refund pool outcome", fixture.raceId(), fixture.poolId())
                    .isEqualTo("VOID_REFUND");
            assertMoney(softly, fixture, "ALL", "void/refund amount", expected.voidRefundAmount(), grossPool);
        }

        softly.assertAll();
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
        return fixture.bets().stream()
                .filter(bet -> !bet.refunded())
                .filter(bet -> selectionKey.equals(bet.selectionKey()))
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
