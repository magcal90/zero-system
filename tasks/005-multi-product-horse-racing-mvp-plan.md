# Task 005: Multi-Product Horse Racing MVP Plan

## Status
Completed on 2026-03-12.

## Goal
Expand the current headless MVP documentation from a single-product showcase to a bounded multi-product horse-racing showcase covering `WIN`, `PLA`, `FCT`, `PFT`, `TCE`, `TRO`, and `QTT`.

## Scope
- Documentation-only MVP planning updates
- No API, schema, or runtime implementation changes
- No expansion to full rulebook coverage beyond the bounded showcase set

## Source Of Truth
1. `docs/architecture/MVP-BOUNDARY.md`
2. `docs/architecture/CODEX-TARGET-HEADLESS-MVP.md`
3. `docs/deployment/HORSE-RACING-MVP-DEMO.md`
4. `docs/architecture/PHASED-IMPLEMENTATION-ROADMAP.md`
5. `docs/architecture/PLATFORM-RESPONSIBILITY-MAP.md`

## Deliverables
- State the bounded representative horse-race product set in the MVP architecture docs
- Align done criteria and evidence requirements to that multi-product showcase
- Add a product verification matrix to the horse-racing demo runbook
- Keep full product breadth and customer/admin history work explicitly out of scope

## Outcome
- `docs/architecture/MVP-BOUNDARY.md` now defines the current MVP as a bounded horse-racing lifecycle showcase across `WIN`, `PLA`, `FCT`, `PFT`, `TCE`, `TRO`, and `QTT`.
- `docs/architecture/CODEX-TARGET-HEADLESS-MVP.md` now aligns Codex priorities, scenarios, and evidence with the same bounded multi-product set.
- `docs/deployment/HORSE-RACING-MVP-DEMO.md` now includes the representative product set and a per-product verification matrix for acceptance, dividend, settlement, and wallet effects.

## Verification
- `tools/verify-docs.sh`

Latest recorded result on 2026-03-12:
- `tools/verify-docs.sh` passed with 0 warning(s)

## Stop Conditions
- Conflicting MVP boundary documents
- Requirement to add product rules or implementation behavior beyond the bounded showcase
- Approval-required action
- Unrepairable documentation verification failure

## Residual Risks
- The planning slice defines the bounded showcase set, but it does not yet prove that every listed product is fully implemented end to end in the current runtime.
- Product-specific result/dividend nuances still need to be reconciled against actual runtime support before the runbook can be treated as executable evidence rather than target scope.
