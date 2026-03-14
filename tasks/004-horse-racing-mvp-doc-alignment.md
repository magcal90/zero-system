# Task 004: Horse Racing MVP Documentation Alignment

## Status
Completed on 2026-03-12.

## Goal
Align the current MVP architecture guidance around the actual showcase target: horse-racing bet placement through dividend calculation, resulting, and settlement.

## Scope
- Documentation-only updates to MVP positioning and demo guidance
- No service contract or schema changes
- No new customer/admin product-surface design

## Source Of Truth
1. `docs/architecture/MVP-BOUNDARY.md`
2. `docs/architecture/CODEX-TARGET-HEADLESS-MVP.md`
3. `docs/architecture/PHASED-IMPLEMENTATION-ROADMAP.md`
4. `docs/architecture/PLATFORM-RESPONSIBILITY-MAP.md`
5. `docs/deployment/INT-001-bootstrap.md`

## Deliverables
- Tighten the MVP architecture docs around the horse-racing lifecycle showcase
- State the minimum supported verification/query surface for the headless MVP
- Add a bounded deployment/demo runbook for the canonical showcase flow
- Keep later-phase customer/support history work explicitly deferred

## Outcome
- `docs/architecture/MVP-BOUNDARY.md` now states the MVP as a complete horse-racing lifecycle proof, including race open, pool activation, resulting, dividend declaration, settlement, and repeatable evidence capture.
- `docs/architecture/CODEX-TARGET-HEADLESS-MVP.md` now aligns Codex priorities and done criteria with the same showcase flow and minimum verification surfaces.
- `docs/deployment/HORSE-RACING-MVP-DEMO.md` now provides the canonical bounded runbook for demonstrating the current MVP headlessly.

## Verification
- `tools/verify-docs.sh`

Latest recorded result on 2026-03-12:
- `tools/verify-docs.sh` passed with 0 warning(s)

## Stop Conditions
- Conflicting MVP boundary documents
- Requirement to introduce new service contracts or API surfaces
- Approval-required action
- Unrepairable documentation verification failure

## Residual Risks
- The runbook defines the target showcase clearly, but the underlying runtime verification may still expose implementation issues until the Docker-backed INT-001 flow is fully green again.
- Customer account-history and admin investigation surfaces remain intentionally deferred and should not be inferred as current MVP commitments.
