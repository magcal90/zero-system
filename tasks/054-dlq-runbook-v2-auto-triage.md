# Task 054: DLQ Runbook v2 and Auto Triage

## Status
Completed.

## Goal
Improve DLQ operations with deterministic reason classification and actionable remediation guidance.

## Scope
1. Extend DLQ scripts to classify common rejection reasons.
2. Produce operator-friendly remediation hints in script output.
3. Update runtime/ops documentation runbooks.

## Acceptance
1. DLQ entries can be triaged by machine-generated categories.
2. Replay/quarantine decisions are supported by explicit reasons.
3. Operators can execute documented recovery steps without hidden knowledge.

## Regression Gate
- `./scripts/run_dlq_replay_certification.sh`
- `./scripts/check_event_pipeline.sh --int001`

## Delivered
1. Added `scripts/dlq_triage_summary.sh` to classify sampled DLQ messages by reason/category per topic.
2. Added support for text and JSON summary outputs for operator triage workflows.
3. Updated `docs/RUNBOOK-DEBEZIUM.md` with DLQ auto-triage usage and category guidance.

## Verification
- `./scripts/dlq_triage_summary.sh --help`
