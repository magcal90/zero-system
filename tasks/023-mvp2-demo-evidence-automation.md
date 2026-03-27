# Task 023: MVP 2.0 WS-5 Demo and Evidence Automation

## Status
Completed on 2026-03-26 (status reconciled on 2026-03-27).

## Goal
Produce a one-command MVP 2.0 evidence bundle with actionable diagnostics for demo readiness and failure triage.

## Scope
- Extend current demo/runtime scripts to produce a repeatable artifact bundle.
- Include connector states, topic samples, DLQ status, and core DB snapshots.
- Capture summary verdict with key identifiers and links/paths to artifacts.
- Ensure failure mode output points to first concrete rejection/root-cause area.
- Document randomized-rehearsal metadata (`runMode`, `seed`, commit SHA) and explicitly mark seed as `N/A` when canonical scripts do not support seeded random generation.

## Source Of Truth
1. `tasks/018-mvp-2.0-10-day-plan.md` (WS-5)
2. `docs/deployment/HORSE-RACING-MVP-DEMO.md`
3. `docs/deployment/HORSE-RACING-MVP-EVIDENCE-CHECKLIST.md`
4. `scripts/verify_runtime_mvp.sh`
5. `scripts/mvp_presentation_view.sh`

## Deliverables
- New or enhanced script for MVP 2.0 evidence pack generation.
- Organized artifact output location with stable naming.
- Runbook update for command usage and artifact interpretation.
- Example captured evidence bundle from a passing run.

## Verification
- Execute the evidence script end-to-end on local compose runtime.
- Validate generated bundle contains connector/topic/DB/summary sections.
- `./tools/verify-docs.sh`

## Stop Conditions
- Evidence requires hidden manual steps to complete.
- Generated output lacks identifiers needed for cross-service traceability.
- Script hangs indefinitely without timeout/diagnostic behavior.
