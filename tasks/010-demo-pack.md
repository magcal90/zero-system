# Task 010: Demo Pack

## Status
Planned on 2026-03-13.

## Goal
Package the bounded horse-racing MVP into a repeatable demo kit that can be executed locally or in a cloud-hosted MVP environment.

## Scope
- Demo scripts, request set, evidence checklist, and runbook packaging
- No customer-facing UI
- No expansion to later-phase support/reporting surfaces

## Source Of Truth
1. `docs/deployment/HORSE-RACING-MVP-DEMO.md`
2. `docs/architecture/MVP-BOUNDARY.md`
3. `docs/architecture/CODEX-TARGET-HEADLESS-MVP.md`
4. `tasks/006-runtime-green.md`
5. `tasks/008-seven-product-runtime-proof.md`
6. `tasks/009-rejection-and-compensation-proof.md`

## Deliverables
- Repeatable script or script set for the bounded MVP demo
- Postman collection or equivalent request payload set
- Worked dividend/payout verification sheet for the showcase products
- Operator/demo checklist for collecting evidence
- Clear local/cloud execution notes for demo presentation

## Verification
- dry-run of the complete demo flow using the packaged artifacts
- `tools/verify-docs.sh`
- runtime/demo checklist completed without hidden manual fixes

## Stop Conditions
- Upstream runtime slices not yet green
- Approval-required action
- Missing canonical payout/rules basis for the demo evidence pack

## Residual Risks
- A usable demo pack still depends on the bounded runtime remaining stable across repeated runs.
- Cloud-hosted demo environments may need environment-specific notes beyond the first packaged version.
