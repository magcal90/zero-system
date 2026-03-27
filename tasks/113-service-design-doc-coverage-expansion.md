# Task 113: Service Design Doc Coverage Expansion

## Status
Completed on 2026-03-27.

## Goal
Fill missing service design briefs so documentation ownership in `AGENTS.md` is reflected in `docs/design/services/`.

## Scope
1. Add/complete service briefs for: wallet, pool, event, event-info, notification, orchestrator (and any other active runtime service missing a brief).
2. Keep format aligned with existing service design docs.
3. Link each service brief to relevant OpenAPI, event contracts, and ADRs.

## Source Of Truth
1. `AGENTS.md`
2. `docs/design/services/`
3. `docs/specs/openapi/`
4. `docs/contracts/events/`
5. `docs/adr/`

## Deliverables
- New/updated docs in `docs/design/services/` for missing services.
- Cross-links to contracts/specs/ADRs per service.
- Minimal drift between service docs and current runtime behavior.

## Verification
- `rg --files docs/design/services`
- `tools/verify-docs.sh`

## Stop Conditions
- Service behavior cannot be documented without unresolved architecture decisions.
- New docs duplicate contradictory statements from ADRs/contracts.
