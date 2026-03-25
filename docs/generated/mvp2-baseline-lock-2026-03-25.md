# MVP 2.0 Baseline Lock (2026-03-25)

## Core Commands
- `./scripts/run_mvp2_final_signoff.sh`
- `./scripts/run_mvp2_readiness_gate.sh --strict`

## Known Artifacts
- `/tmp/mvp2-final-signoff-summary.json`
- `/tmp/runtime-slo-summary.json`
- `/tmp/runtime-chaos-pack-summary.json`
- `/tmp/settlement-wallet-reconciliation.json`
- `/tmp/dlq-cert-summary.json`
- `/tmp/int001-latency.json`

## Delta Rules
1. Any strict-gate failure after this baseline is a regression.
2. New warnings in outbox/lag checks require explicit sign-off.
3. Chaos pack must remain PASS for all bounded drills.
