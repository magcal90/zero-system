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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class LocalCalculatedDividendMvpTest {

    private static final Instant DECLARED_AT = Instant.parse("2026-07-11T00:00:00Z");
    private static final List<String> FIXTURES = List.of(
            "dividend/local/local-win-simple.json",
            "dividend/local/local-place-simple.json",
            "dividend/local/local-forecast-simple.json",
            "dividend/local/local-place-forecast-simple.json",
            "dividend/local/local-tierce-simple.json",
            "dividend/local/local-fraction-rounding.json"
    );

    @ParameterizedTest(name = "{0}")
    @MethodSource("fixtures")
    void derivesLocalCalculatedDividendValuesFromBetDataAndRaceResult(LocalDividendFixture fixture) {
        LocalDividendFixture.Expected expected = fixture.expected();
        assertThat(fixture.product())
                .as("race=%s pool=%s product should match pool type for local fixture", fixture.raceId(), fixture.poolId())
                .isEqualTo(fixture.poolType());
        assertThat(fixture.declaredStarterCount())
                .as("race=%s pool=%s declared starter count", fixture.raceId(), fixture.poolId())
                .isGreaterThan(0);
        assertThat(fixture.roundingPolicy())
                .as("race=%s pool=%s rounding policy", fixture.raceId(), fixture.poolId())
                .isEqualTo("WHOLE_DOLLAR_DOWN");

        BigDecimal grossPool = grossPool(fixture);
        assertMoney(fixture, "ALL", "gross pool investment", expected.grossPool(), grossPool);

        BigDecimal refundAmount = refundAmount(fixture);
        assertMoney(fixture, "ALL", "refund amount", expected.refundAmount(), refundAmount);

        BigDecimal netInvestment = grossPool.subtract(refundAmount).setScale(2, RoundingMode.UNNECESSARY);
        assertMoney(fixture, "ALL", "net investment", expected.netInvestment(), netInvestment);

        BigDecimal takeout = netInvestment.multiply(fixture.takeoutRate()).setScale(2, RoundingMode.HALF_UP);
        assertMoney(fixture, "ALL", "commission/tax/takeout", expected.takeout(), takeout);

        BigDecimal netPool = netInvestment.subtract(takeout).setScale(2, RoundingMode.UNNECESSARY);
        assertMoney(fixture, "ALL", "net pool", expected.netPool(), netPool);

        List<RaceRunnerResult> raceResult = raceResult(fixture);
        List<String> winningSelections = WinningSelectionKeyBuilder.winningKeys(
                BetPoolType.valueOf(fixture.poolType()),
                raceResult
        );
        assertThat(winningSelections)
                .as("race=%s pool=%s winning selections", fixture.raceId(), fixture.poolId())
                .containsExactlyElementsOf(expected.winningSelections());

        Map<Integer, BigDecimal> selectionTotals = selectionTotals(fixture);
        DividendCalculator calculator = new DividendCalculator();
        DividendDeclaration declaration = calculator.declare(new DividendCalculator.DividendContext(
                fixture.poolId(),
                fixture.raceId(),
                fixture.poolType(),
                grossPool,
                netPool,
                selectionTotals,
                raceResult,
                DECLARED_AT,
                "LOCAL_CALCULATED_MVP",
                "SGD"
        ));

        for (LocalDividendFixture.SelectionExpected selection : expected.theoreticalWinningSelections()) {
            assertThat(selection.backedStatus())
                    .as("race=%s pool=%s selection=%s backed status", fixture.raceId(), fixture.poolId(), selection.selectionKey())
                    .isEqualTo("BACKED");
            assertThat(selection.resultStatus())
                    .as("race=%s pool=%s selection=%s result status", fixture.raceId(), fixture.poolId(), selection.selectionKey())
                    .isEqualTo("PAYABLE");

            BigDecimal actualTheoreticalWeight = theoreticalAllocationWeight(winningSelections.size());
            assertMoney(fixture, selection.selectionKey(), "theoretical allocation weight", selection.theoreticalAllocationWeight(), actualTheoreticalWeight);

            BigDecimal actualFinalWeight = actualTheoreticalWeight;
            assertMoney(fixture, selection.selectionKey(), "final payout allocation weight", selection.finalPayoutAllocationWeight(), actualFinalWeight);

            BigDecimal actualAllocation = monetaryAllocation(netPool, winningSelections.size());
            assertMoney(fixture, selection.selectionKey(), "allocated net pool", selection.allocatedNetPool(), actualAllocation);

            BigDecimal actualWinningUnits = winningUnits(fixture, selection.selectionKey());
            assertMoney(fixture, selection.selectionKey(), "winning units", selection.winningUnits(), actualWinningUnits);

            BigDecimal actualRawDividend = actualAllocation.divide(actualWinningUnits, 8, RoundingMode.HALF_UP);
            assertMoney(fixture, selection.selectionKey(), "raw calculated dividend", selection.rawDividend(), actualRawDividend);

            BigDecimal actualDeclaredDividend = declaration.dividends()
                    .get(selectionIndex(selection.selectionKey()))
                    .setScale(2, RoundingMode.UNNECESSARY);
            assertMoney(fixture, selection.selectionKey(), "declared dividend", selection.declaredDividend(), actualDeclaredDividend);

            BigDecimal actualPayable = actualDeclaredDividend.multiply(actualWinningUnits).setScale(2, RoundingMode.UNNECESSARY);
            assertMoney(fixture, selection.selectionKey(), "dividend payable", selection.dividendPayable(), actualPayable);

            BigDecimal actualFraction = actualAllocation.subtract(actualPayable).setScale(2, RoundingMode.UNNECESSARY);
            assertMoney(fixture, selection.selectionKey(), "fraction/surplus", selection.fraction(), actualFraction);

            BigDecimal actualSubsidyTopUp = actualPayable.subtract(actualAllocation).max(BigDecimal.ZERO).setScale(2, RoundingMode.UNNECESSARY);
            assertMoney(fixture, selection.selectionKey(), "subsidy/top-up", selection.subsidyTopUp(), actualSubsidyTopUp);
        }

        SettlementComputation computation = new SettlementCalculator().settle(
                settlementBets(fixture),
                Map.of(),
                selectionRefDividends(expected.theoreticalWinningSelections()),
                DECLARED_AT
        );
        assertMoney(fixture, "ALL", "settlement total", expected.settlementTotal(), computation.totalPayout());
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

    private BigDecimal theoreticalAllocationWeight(int winningSelectionCount) {
        return BigDecimal.ONE.divide(BigDecimal.valueOf(winningSelectionCount), 8, RoundingMode.HALF_UP);
    }

    private BigDecimal monetaryAllocation(BigDecimal netPool, int winningSelectionCount) {
        return netPool.divide(BigDecimal.valueOf(winningSelectionCount), 2, RoundingMode.HALF_UP);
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

    private Map<CanonicalSelectionRef, BigDecimal> selectionRefDividends(List<LocalDividendFixture.SelectionExpected> selections) {
        Map<CanonicalSelectionRef, BigDecimal> dividends = new LinkedHashMap<>();
        for (LocalDividendFixture.SelectionExpected selection : selections) {
            dividends.put(selectionRef(selection.selectionKey()), selection.declaredDividend());
        }
        return dividends;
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

    private void assertMoney(LocalDividendFixture fixture,
                             String selectionKey,
                             String field,
                             BigDecimal expected,
                             BigDecimal actual) {
        assertThat(actual)
                .as("race=%s pool=%s selection=%s field=%s expected=%s actual=%s",
                        fixture.raceId(), fixture.poolId(), selectionKey, field, expected, actual)
                .isEqualByComparingTo(expected);
    }
}
