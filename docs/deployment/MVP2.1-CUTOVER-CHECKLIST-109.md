# MVP 2.1 Readiness and Cutover Checklist (Slice 109)

## Decision Record
- Date: 2026-03-26
- Target: MVP 2.1 demo cutover
- Final decision: `GO` / `NO_GO` (fill after execution)

## Blocking Criteria (Must Pass)
1. Runtime and recovery gates:
- `./scripts/run_mvp2_readiness_gate.sh --strict`
- `./scripts/run_mvp2_final_signoff.sh`

2. Contract and governance gates:
- `python3 scripts/check_event_contract_compatibility.py`
- `./scripts/check_event_catalog_idempotency.sh`
- `python3 scripts/lint_openapi.py`

3. Financial integrity:
- `./scripts/reconcile_settlement_wallet.sh --older-than-minutes 240 --limit 200 --strict`

## Required Evidence Artifacts
- `/tmp/mvp2-final-signoff-summary.json`
- `/tmp/runtime-slo-summary.json`
- `/tmp/settlement-wallet-reconciliation.json`
- Latest evidence bundle from `./scripts/build_mvp2_evidence_bundle.sh`
- Event-info evidence reference:
  - `docs/deployment/EVENT-INFO-EVIDENCE-PACK.md`

## Non-Blocking (Allowed to Defer)
- Presentation polish that does not change runtime correctness.
- Non-critical performance tuning ideas not tied to correctness/SLO failures.

## Residual Risks
- Mixed-format ID migration still requires compatibility monitoring until UUID-only assumptions are fully eliminated.
- Runtime chaos scenarios should continue in rehearsal runs even after cutover approval.

## Handoff Package
- Readiness summary JSON
- Evidence bundle path
- First-failure command/root cause if any gate fails
- Blocker table with owner and ETA

