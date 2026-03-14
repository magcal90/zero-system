# Task 003: SDD Documentation Stabilization

## Status
Completed on 2026-03-12.

## Goal
Close the remaining tracked SDD documentation gaps after the INT-001 and INT-002 slices have stabilized the bounded local workflow.

## Scope
- Documentation-only cleanup for tracked open items in `docs/TODO-SDD.md`
- No service contract, schema, or architecture changes
- No unrelated wording cleanup outside the tracked files

## Source Of Truth
1. `docs/TODO-SDD.md`
2. `docs/services/sale-terminal-service/overview.md`
3. `docs/services/online-sale-service/overview.md`
4. `docs/rules/horse-race/10-bet-types/a5-place-forecast-betting.md`

## Deliverables
- Replace stub-level API references in the sale-terminal and online-sale service overviews with concrete links or explicit bounded statements
- Resolve or retire the tracked TODO verification markers in the place-forecast rule doc
- Update `docs/TODO-SDD.md` to reflect the resulting status
- Keep `tools/verify-docs.sh` green

## Outcome
- `docs/services/sale-terminal-service/overview.md` now points to the canonical wagering OpenAPI spec and explicitly states that there is no dedicated sale-terminal service contract yet.
- `docs/services/online-sale-service/overview.md` now points to the canonical wagering OpenAPI spec and explicitly states that there is no dedicated online-sale service contract yet.
- `docs/rules/horse-race/10-bet-types/a5-place-forecast-betting.md` no longer contains open verification TODO markers; the dead-heat fractions and insufficient-finisher wording are reconciled to the reproduced Appendix A5 excerpt.
- `docs/TODO-SDD.md` now marks the three tracked backlog items as closed.

## Verification
- `tools/verify-docs.sh`
- `scripts/run_contract_tests.sh`

Latest recorded result on 2026-03-12:
- `tools/verify-docs.sh` passed with 14 tracked warning(s)
- `scripts/run_contract_tests.sh` passed (25 tests, 0 failures)

## Stop Conditions
- Missing authoritative source material for the rulebook verification item
- Contract conflict discovered while updating service API references
- Approval-required action
- Unrepairable verification failure

## Residual Risks
- The SDD tracker items are closed, but the repository still carries separate tracked header-governance warnings for other horse-race rule docs.
- Sale-terminal and online-sale remain placeholder modules until dedicated service contracts are introduced.
