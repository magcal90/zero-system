# Task 022: MVP 2.0 WS-4 Minimum Dividend Rule

## Status
Completed.

## Goal
Introduce a configurable minimum dividend policy that coexists with current rounding-down rules and is verified end-to-end.

## Scope
- Define canonical minimum-dividend rule in docs/rules/contracts.
- Implement rule in dividend and settlement calculation path.
- Support configuration of minimum dividend value and applicability.
- Add unit/integration tests for edge cases with rounding + breakage interaction.

## Source Of Truth
1. `tasks/018-mvp-2.0-10-day-plan.md` (WS-4)
2. `docs/rules/rounding-rules.md`
3. `docs/deployment/HORSE-RACING-MVP-PAYOUT-SHEET.md`
4. `dividend-service/`
5. `settlement-service/`

## Deliverables
- Updated documented rule behavior with worked examples.
- Code changes in dividend/settlement paths for minimum dividend handling.
- Test suite additions proving expected declared dividend and payout outcomes.
- Backward-compatibility note for existing demos/tests.

## Verification
- `mvn -pl dividend-service/dividend-domain/dividend-domain-core,settlement-service/settlement-domain/settlement-domain-core -am -Dtest=DividendCalculatorTest,SettlementCalculatorTest -Dsurefire.failIfNoSpecifiedTests=false test`
- `mvn -pl dividend-service/dividend-application,settlement-service/settlement-application -am -DskipTests test-compile`
- Minimum-dividend branch covered by:
  - `DividendCalculatorTest#appliesMinimumDividendAfterRoundingWhenConfiguredForPoolType`
  - `SettlementCalculatorTest#appliesConfiguredMinimumDividendWhenDeclaredDividendIsBelowFloor`

## Stop Conditions
- Rule behavior differs between docs and executable code.
- Minimum-dividend logic bypasses existing rounding policy without explicit decision.
- Settlement payouts become non-reproducible from published rules.
