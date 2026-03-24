# Task 045: DLQ Replay Certification Slice

## Status
Completed.

## Delivered
- Added `scripts/run_dlq_replay_certification.sh`:
  - seeds a devtest DLQ topic,
  - replays to quarantine,
  - captures summary artifact `/tmp/dlq-cert-summary.json`.

## Verification
- Included in `scripts/run_mvp2_readiness_gate.sh`.
