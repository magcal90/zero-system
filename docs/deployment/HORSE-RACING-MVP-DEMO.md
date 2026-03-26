# Horse Racing MVP Demo Flow

## Purpose
This runbook defines the bounded demo flow for the current headless MVP.

The goal is to showcase one complete horse-racing wagering lifecycle across a bounded representative product set:

1. create and open a race
2. activate the matching product pools
3. place the representative showcase bets
4. verify wallet debit and ticket issuance
5. close and result the race
6. verify dividend declaration
7. verify settlement and wallet payout

This is the canonical demonstration of the current MVP. Customer channels, support tooling, and account-wide history are out of scope for this runbook.

The bounded showcase products are:

- `WIN`
- `PLA`
- `FCT`
- `PFT`
- `TCE`
- `TRO`
- `QTT`

## Required Services
The minimum runnable stack is:

- `event-service`
- `wallet-service`
- `wagering-service`
- `pool-service`
- `dividend-service`
- `settlement-service`
- `notification-service`
- `postgres`
- `kafka`
- `connect`

## Required Infrastructure Conditions
Before starting the demo, confirm:

- Docker Compose stack is clean or intentionally reused
- Kafka Connect is reachable
- active Debezium outbox connectors are `RUNNING`
- expected canonical topics and `.dlq` topics exist
- no required service is failing health checks

The current bounded runtime command is:

```bash
./scripts/verify_runtime_mvp.sh
```

For the happy path only:

```bash
./scripts/run_int001_happy_path.sh
```

## Seeded Randomized Scenario Mode
This runbook now distinguishes between:

- deterministic showcase execution (current default)
- seeded randomized execution (target MVP-ready mode)

Current implementation status:

- `scripts/run_mvp_showcase_products.sh` randomizes run identifiers (`raceId`, `meetingId`, request/ticket/bet IDs).
- Bet selection matrix and race result payload remain deterministic (`officialOutcome: "1-2-3-4"` in the current script).
- There is no first-class seed input yet that deterministically regenerates a random bet set and random race result set.

Operational guidance until seed support is added:

- Treat each showcase run as a unique-data rehearsal because IDs are regenerated every run.
- Capture run start time and all generated IDs so evidence can be replayed and diagnosed.
- Mark "seed" as `N/A` in evidence records when using current scripts.

## Live Presentation Visibility (DB + Event Queue)
For MVP presentation mode, run this in a separate terminal while executing demo steps:

```bash
./scripts/mvp_presentation_view.sh --int001
```

This provides a rolling snapshot of:
- container status (`docker compose ps`)
- Kafka topics + connector state + DLQ health (`scripts/check_event_pipeline.sh`)
- service database state, outbox rows, and key domain tables (`scripts/db_debugger.sh`)

Useful variants:

```bash
# One-time snapshot
./scripts/mvp_presentation_view.sh --int001 --once

# Slower refresh (15s)
./scripts/mvp_presentation_view.sh --int001 --interval 15
```

Browser views for audience-friendly screens:
- Kafka UI: <http://localhost:8088>
- Kafka Connect connectors: <http://localhost:18083/connectors>

For event-info focused evidence capture:
- `docs/deployment/EVENT-INFO-EVIDENCE-PACK.md`

## Dedicated Roll-Bet Runtime Proof
To prove the orchestrated roll-bet event chain (`roll-bet.placed.v1 -> roll-bet.continued.v1 -> roll-bet.completed.v1`) run:

```bash
./scripts/run_rollbet_runtime_proof.sh
```

Artifacts produced:
- `/tmp/rollbet-orchestrator-events.log`
- `/tmp/rollbet-workflow.json`

## Dedicated Notification Runtime Proof
To prove `notification-service` consumes event streams and emits notification records, run:

```bash
./scripts/run_notification_runtime_proof.sh
```

Artifact produced:
- `/tmp/notif-proof-result.json`

## Query Examples (WS-2)
Use these during demo troubleshooting and transaction trace drill-down:

```bash
# Account ticket history
curl -s "http://localhost:8084/api/v1/wagering/accounts/acct-demo-1/tickets?page=0&size=20"

# Account bet transaction history (optional pool filter)
curl -s "http://localhost:8084/api/v1/wagering/accounts/acct-demo-1/bet-transactions?page=0&size=20&poolId=WIN"

# Ticket trace by one key only
curl -s "http://localhost:8084/api/v1/wagering/tickets/trace?betId=bet-demo-1"

# Settlement lookup by bet/ticket
curl -s "http://localhost:8086/api/v1/settlements/bets/bet-demo-1"
curl -s "http://localhost:8086/api/v1/settlements/tickets/ticket-demo-1"

# Event-info projection list
curl -s "http://localhost:8089/api/v1/event-info/races"

# Wallet transactions by account
curl -s "http://localhost:8082/api/v1/wallets/accounts/acct-demo-1/transactions?page=0&size=20"
```

Wagering query contract note:
- `GET /api/v1/wagering/tickets` (by `requestId`), `GET /api/v1/wagering/tickets/{ticketId}`, and
  `GET /api/v1/wagering/tickets/trace` return empty-body `404` / `400` in current runtime behavior.

## Canonical Demo Steps

### 1. Create and open a race
Use `event-service` to create a race with the intended pool identifier and then open the race.

Evidence to capture:

- `raceId`
- `poolId`
- race create/open response
- race lifecycle events

### 2. Create and activate the pools
Use `pool-service` to create the matching pools and move them to `ACTIVE`.

Minimum product set:

- `WIN`
- `PLA`
- `FCT`
- `PFT`
- `TCE`
- `TRO`
- `QTT`

Evidence to capture:

- pool create/activate responses
- pool views after activation

### 3. Place the representative showcase bets
Use `wagering-service` to place one or more account-wallet bets against the active race/pools.

The planned showcase products are:

- `WIN`
- `PLA`
- `FCT`
- `PFT`
- `TCE`
- `TRO`
- `QTT`

Evidence to capture:

- request payload
- response payload
- product type
- `requestId`
- `ticketId`
- `betId`
- correlation identifier

Recommended verification matrix:

| Product | Accepted | Ticket Issued | Dividend Declared | Settlement Verified | Wallet Effect Verified |
|---|---|---|---|---|---|
| `WIN` | Yes | Yes | Yes | Yes | Yes |
| `PLA` | Yes | Yes | Yes | Yes | Yes |
| `FCT` | Yes | Yes | Yes | Yes | Yes |
| `PFT` | Yes | Yes | Yes | Yes | Yes |
| `TCE` | Yes | Yes | Yes | Yes | Yes |
| `TRO` | Yes | Yes | Yes | Yes | Yes |
| `QTT` | Yes | Yes | Yes | Yes | Yes |

### 4. Verify wallet debit and ticket issuance
Inspect the resulting state:

- ticket detail from `wagering-service`
- wallet balance from `wallet-service`
- wallet transaction history showing the debit

Minimum query surface for this step:

- `GET /api/v1/wagering/tickets/{ticketId}`
- `GET /api/v1/wallets/{walletId}`
- `GET /api/v1/wallets/{walletId}/transactions`

### 5. Close and result the race
Use `event-service` to close the race and publish the official result.

Evidence to capture:

- close/result request and response
- race result event
- identifiers used in the result payload

### 6. Verify dividend declaration
Confirm that the closed pools and official result produced dividend declarations for the bounded product set.

Evidence to capture:

- relevant `zero.dividend.evt.v1` events
- declared pool identifiers match the active pools
- no related DLQ entry

### 7. Verify settlement and wallet payout
Confirm that `settlement-service` produced the final settlements and that `wallet-service` applied the winning credits where applicable.

Evidence to capture:

- settlement query responses
- wallet transaction history showing payout or final no-win state by showcased ticket
- final wallet balance

Minimum query surface for this step:

- `GET /api/v1/settlements/pools/{poolId}`
- `GET /api/v1/settlements/{settlementId}`
- `GET /api/v1/wallets/{walletId}/transactions`

## Required Demo Artifacts
Every MVP demo run should be able to produce:

- request/response evidence for each API step
- identifiers: `traceId`, `correlationId`, `ticketId`, `betId`, `raceId`, `poolId`, `walletId`
- product type for each showcased ticket
- event evidence across the wagering, pool, dividend, settlement, and wallet topics
- final state evidence from ticket, pool, settlement, and wallet queries
- log evidence for failure diagnosis when a step breaks

Primary packaged artifacts:

- [HORSE-RACING-MVP-REQUEST-SET.md](/home/magcyh/projects/zero-system/docs/deployment/HORSE-RACING-MVP-REQUEST-SET.md)
- [HORSE-RACING-MVP-PAYOUT-SHEET.md](/home/magcyh/projects/zero-system/docs/deployment/HORSE-RACING-MVP-PAYOUT-SHEET.md)
- [HORSE-RACING-MVP-EVIDENCE-CHECKLIST.md](/home/magcyh/projects/zero-system/docs/deployment/HORSE-RACING-MVP-EVIDENCE-CHECKLIST.md)

Optional bundle command (for a single packaged output):

```bash
./scripts/build_mvp2_evidence_bundle.sh
```

## Troubleshooting For Randomized-Rehearsal Runs
Use this order to isolate first failure:

1. `./scripts/check_event_pipeline.sh --int001`
2. `./scripts/db_debugger.sh --int001`
3. `./scripts/bet_timeline.sh --int001`
4. `./scripts/debug_system.sh --int001`

If the run fails before settlement/dividend:

- verify race close/result API responses and identifiers
- verify connector status is `RUNNING` for active services
- check matching `.dlq` topics for request/correlation IDs from the failed run

Known limitation:

- A reproducible seeded random generator for bets/results is not yet wired in the canonical demo scripts.

## MVP-Supported Query Surface
The current MVP supports these verification queries:

- ticket detail lookup
- account ticket history lookup
- ticket trace lookup by `requestId` / `ticketId` / `betId` / `correlationId`
- account bet transaction history lookup
- pool detail / estimate lookup
- settlement lookup by pool / settlement / bet / ticket identifier
- wallet balance and wallet transaction history

Those queries must support verification for the bounded showcase set:

- `WIN`
- `PLA`
- `FCT`
- `PFT`
- `TCE`
- `TRO`
- `QTT`

The current MVP does not require:

- customer-facing ticket list UI
- admin support case tooling
- broad reporting read models

## Failure Diagnosis
When the demo fails, diagnose in this order:

1. service health endpoints
2. Kafka Connect and outbox connector status
3. DLQ topic presence and contents
4. service logs filtered by `ticketId`, `betId`, `poolId`, `raceId`, or `walletId`
5. database and artifact inspection via the bounded debug scripts

Useful commands:

```bash
docker compose logs <service-name> --tail=200
./scripts/check_event_pipeline.sh --int001
./scripts/db_debugger.sh --int001
./scripts/bet_timeline.sh --int001
./scripts/debug_system.sh --int001
```

## Out Of Scope
This runbook deliberately excludes:

- customer web or mobile channels
- operator portal flows
- full horse-race product breadth beyond `WIN`, `PLA`, `FCT`, `PFT`, `TCE`, `TRO`, and `QTT`
- support case management
- reporting platform concerns

Those belong to later roadmap phases after the transactional showcase is stable.
