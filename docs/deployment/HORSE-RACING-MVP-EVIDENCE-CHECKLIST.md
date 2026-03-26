# Horse Racing MVP Evidence Checklist

## Purpose
Use this checklist during the bounded MVP walkthrough so the demo produces complete evidence without relying on memory.

## Pre-Run
- `docker compose` stack clean or intentionally reused
- `postgres`, `kafka`, `connect` healthy
- required services healthy:
  - `event-service`
  - `wallet-service`
  - `wagering-service`
  - `pool-service`
  - `dividend-service`
  - `settlement-service`
- active outbox connectors `RUNNING`
- no expected DLQ backlog for the demo request IDs
- wallet balances seeded for demo accounts

## Happy Path Evidence
- race create response captured
- race open response captured
- all seven pool create responses captured
- all seven pool activation responses captured
- ticket placement request and response captured for:
  - `WIN`
  - `PLA`
  - `FCT`
  - `PFT`
  - `TCE`
  - `TRO`
  - `QTT`
- ticket detail captured for each showcased ticket
- wallet debit transaction captured for each showcased ticket
- race close response captured
- race result publish response captured
- dividend declaration captured for each product pool
- settlement query captured for each product pool
- wallet payout or final no-win state captured for each showcased account

## Negative Path Evidence
- rejected-after-close ticket reaches `REJECTED`
- `failure_reason = POOL_CLOSED`
- debit observed before refund
- refund observed with `refund:<ticketId>:<betId>` reference
- downstream-failure ticket reaches `REJECTED`
- `failure_reason = SYSTEM_ERROR`
- debit observed before refund
- refund observed with `refund:<ticketId>:<betId>` reference
- no matching wallet DLQ entries for exercised request IDs

## Cross-Cut Identifiers
Capture these for every showcased path:
- `requestId`
- `correlationId`
- `ticketId`
- `betId`
- `raceId`
- `poolId`
- `walletId`
- `settlementId` when applicable

## Seeded Randomization Metadata
Capture these fields for randomized rehearsals:

- `runMode` = `deterministic-showcase` or `seeded-random`
- `seed` value (if supported by the executed script)
- script version/commit (`git rev-parse --short HEAD`)

Current limitation:

- Canonical showcase scripts currently have no explicit seed parameter for random bet/result generation.
- When using `run_mvp_showcase_products.sh`, record `seed = N/A`.

## Topic/Event Evidence
- `zero.event.evt.v1`
- `zero.wagering.cmd.v1`
- `zero.wagering.evt.v1`
- `zero.pool.evt.v1`
- `zero.dividend.evt.v1`
- `zero.settlement.evt.v1`
- `zero.wallet.cmd.v1`
- `zero.wallet.evt.v1`

## Event-Info Evidence (Slice 098)
- event-info race list snapshot captured (`/api/v1/event-info/races`)
- event-info race detail snapshot captured for showcased `raceId`
- event-info `race_view` DB snapshot captured
- event-info `pool_view` DB snapshot captured
- identifiers align across event pipeline, event-info API, and event-info DB snapshots

## Runtime Commands
- `./scripts/run_mvp_showcase_products.sh`
- `./scripts/run_mvp_negative_paths.sh`
- `./scripts/build_mvp2_evidence_bundle.sh`
- `./scripts/check_event_pipeline.sh --int001`
- `./scripts/db_debugger.sh --int001`
- `./scripts/bet_timeline.sh --int001`
- `./scripts/mvp_presentation_view.sh --int001 --once`

## Readiness Notes (Slice 099)
- readiness gate should include:
  - `./scripts/run_int001_happy_path.sh`
  - `./scripts/run_rollbet_runtime_proof.sh`
  - `./scripts/run_rollbet_recovery_proof.sh`
  - `./scripts/run_mvp_randomized_scenario.sh --seed 20260326 --bets-per-pool 100 --runner-count 12 --skip-build`
  - `./scripts/check_event_pipeline.sh --int001`
  - `python3 scripts/lint_openapi.py`
- capture first-failure command and root cause if any gate fails.
- mark final status as `GO` or `NO_GO` with blocker list.

## Cloud Presentation Notes
- pre-build images if demo time is constrained
- pre-seed wallets and optionally pre-create race/pools
- keep one operator terminal for logs and one for API/query evidence
- capture final screenshot set:
  - ticket detail
  - wallet transactions
  - settlement query
  - connector status
