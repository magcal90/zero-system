# MVP 2.0 Readiness Notes (Slice 099)

## Purpose
Define the closure checklist for hardening + roll-bet + event-info readiness.

For MVP 2.1 cutover sign-off, use:
- `docs/deployment/MVP2.1-CUTOVER-CHECKLIST-109.md`

## Mandatory Gate Sequence
Run in order:

```bash
./scripts/run_int001_happy_path.sh
./scripts/run_rollbet_runtime_proof.sh
./scripts/run_rollbet_recovery_proof.sh
./scripts/run_mvp_randomized_scenario.sh --seed 20260326 --bets-per-pool 100 --runner-count 12 --skip-build
./scripts/check_event_pipeline.sh --int001
python3 scripts/lint_openapi.py
```

## Required Evidence
- Command output or artifacts for each gate step.
- First-failure command and root cause if any step fails.
- Final `GO` / `NO_GO` decision with blocker list.

## Blocking Criteria
- Any failing mandatory gate.
- Missing event-info projection evidence (`docs/deployment/EVENT-INFO-EVIDENCE-PACK.md`).
- Contract/spec lint failure for changed docs/specs.

## Non-Blocking Notes
- Performance tuning ideas without correctness impact can remain as follow-up.
- Additional demo polish can be deferred if all mandatory gates pass.
