# Task 009: Rejection And Compensation Proof

## Status
Completed on 2026-03-14.

## Goal
Prove that the bounded MVP stack handles rejected-after-close and compensation/refund scenarios without leaving unsafe money or ticket state.

## Scope
- Negative-path runtime verification for the bounded MVP stack
- Rejected bet after race/pool close
- Compensation/refund after downstream failure
- No later-phase operational tooling or support UI work

## Source Of Truth
1. `docs/architecture/MVP-BOUNDARY.md`
2. `docs/architecture/CODEX-TARGET-HEADLESS-MVP.md`
3. `docs/design/domain/usecases/UC-001-PlaceBet.md`
4. `docs/design/domain/usecases/UC-005-SettlePayouts-RejectFlow.md`
5. `docs/adr/ADR-014-resilience-and-error-handling-strategy.md`

## Deliverables
- One verified rejected-after-close scenario
- One verified downstream-failure compensation/refund scenario
- Evidence that wallet and ticket/bet state remain consistent
- Diagnostic trail proving why the failure occurred and how consistency was restored

## Verification
- bounded runtime execution with explicit negative-path scenarios
- wallet transaction history checks
- ticket/settlement state checks
- event and DLQ verification where relevant

## Stop Conditions
- Approval-required action
- Missing runtime support for injecting the bounded failure scenario
- Unrepairable runtime failure unrelated to the intended negative-path proof

## Residual Risks
- The bounded proof may still omit some rare retry/interleaving cases until broader resilience testing is added.
- Compensation correctness depends on the canonical event and idempotency behavior already being stable.

## Outcome
- Verified rejected-after-close flow end to end against the bounded MVP stack.
- Verified downstream-failure compensation/refund flow end to end against the bounded MVP stack.
- Confirmed ticket state returns `REJECTED` and wallet balance returns to the seeded value after refund in both scenarios.
- Confirmed no matching wallet-command DLQ entries were produced for the exercised request IDs.

## Latest Verification
- `bash scripts/run_mvp_negative_paths.sh`
- Scenario 1:
  - wallet debit observed for `ticket-neg-close-1`
  - ticket `req-neg-close-1` reached `REJECTED`
  - saga `failure_reason = POOL_CLOSED`
  - wallet refund observed for `refund:ticket-neg-close-1:bet-neg-close-1`
- Scenario 2:
  - wallet debit observed for `ticket-neg-system-1`
  - ticket `req-neg-system-1` reached `REJECTED`
  - saga `failure_reason = SYSTEM_ERROR`
  - wallet refund observed for `refund:ticket-neg-system-1:bet-neg-system-1`

## Notes
- The negative-path runner now verifies rejection reason from `wagering.wagering_bet_saga.failure_reason`, not the ticket query response.
- Refund commands use a distinct reference format `refund:<ticketId>:<betId>` so wallet idempotency does not collide with the original debit reference.
