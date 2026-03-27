# Task 098: Event-Info Demo Evidence Pack

## Status
Completed on 2026-03-26 (status reconciled on 2026-03-27).

## Goal
Produce inspectable event-info evidence artifacts for MVP presentation (database + queue + query view consistency).

## Scope
1. Add/extend scripts that snapshot event-info DB state and relevant Kafka topics.
2. Correlate projection rows with runtime scenario identifiers.
3. Document evidence extraction steps for repeatable demo runs.

## Acceptance
1. Evidence bundle includes event stream sample + projection snapshot + API sample.
2. Artifacts are reproducible from scripted run.
3. Evidence ties back to raceId/poolId/ticketId/betId for traceability.

## Regression Gate
- `./scripts/mvp_presentation_view.sh`
- `./scripts/verify_runtime_mvp.sh`
