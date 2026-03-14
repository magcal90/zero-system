# Task 007: Rounding Policy Alignment

## Status
Completed on 2026-03-13.

## Goal
Establish one canonical dividend and payout rounding policy across rules, contracts, and implementation guidance.

## Scope
- Documentation and contract alignment for dividend/payout rounding
- Implementation alignment only if required by the chosen canonical policy
- No introduction of minimum-dividend behavior in this slice

## Source Of Truth
1. `docs/design/domain/rules/rounding-rules.md`
2. `docs/design/domain/rules/settlement-formulas.md`
3. `docs/contracts/dividends/ROUNDING-POLICY.md`
4. `docs/design/domain/rules/settlement-rules.md`
5. relevant settlement/dividend implementation modules

## Deliverables
- One canonical rounding rule with no conflicting docs
- Formula examples aligned to the canonical rule
- Contract wording aligned to the same policy
- Implementation guidance or implementation fix if current runtime behavior differs

## Verification
- `tools/verify-docs.sh`
- targeted tests covering dividend declaration/payout rounding if code changes are required

## Stop Conditions
- Conflicting authoritative source material
- Requirement to introduce a new payout business rule beyond rounding
- Approval-required action
- Unrepairable verification failure

## Residual Risks
- Aligning rounding policy does not solve future minimum-dividend design questions.
- Historical examples or older generated docs may still need follow-up cleanup after the canonical rule is chosen.

## Outcome
- Canonical rounding policy is now whole-dollar truncation for dividend declaration and payout.
- Dividend implementation metadata and tests were aligned from `NEAREST_TENTH` to `WHOLE_DOLLAR_DOWN`.
- Contract/docs were updated so the repo no longer claims nearest-`0.10` rounding is active.

## Verification
- `./tools/verify-docs.sh`
- `mvn -pl tests/contract-tests test -Dtest=RoundingPolicyContractTest -Dsurefire.failIfNoSpecifiedTests=false`
- `mvn -pl dividend-service/dividend-domain/dividend-domain-core -am test -Dtest=DividendCalculatorTest -Dsurefire.failIfNoSpecifiedTests=false`
- `mvn -pl settlement-service/settlement-domain/settlement-application-service -am test -Dtest=SettlementProcessingServiceTest -Dsurefire.failIfNoSpecifiedTests=false`
