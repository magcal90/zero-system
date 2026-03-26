# Task 104: Event-Info Replay Rebuild Proof

## Status
Completed (2026-03-26).

## Implementation Notes
- Added rebuild proof automation: `scripts/run_eventinfo_rebuild_proof.sh`.
- Integrated into final signoff flow: `scripts/run_mvp2_final_signoff.sh`.

## Goal
Prove event-info read model can be rebuilt from Kafka replay with deterministic parity.

## Scope
1. Add rebuild procedure/script for event-info projection store.
2. Capture before/after parity checks for key race/pool fields.
3. Document replay caveats and operator recovery steps.

## Acceptance
1. Rebuild flow reproduces expected projection state from event stream.
2. Parity report highlights mismatches deterministically.
3. Procedure is runnable by operators without manual patching.

## Regression Gate
- `mvn -pl event-info-service -am test -DskipITs`
- `./scripts/check_event_pipeline.sh --int001`
