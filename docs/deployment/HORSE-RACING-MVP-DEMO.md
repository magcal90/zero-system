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

## MVP-Supported Query Surface
The current MVP supports these verification queries:

- ticket detail lookup
- pool detail / estimate lookup
- settlement lookup by pool or settlement identifier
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

- account-wide bet history API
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
- account-wide ticket or bet history
- full horse-race product breadth beyond `WIN`, `PLA`, `FCT`, `PFT`, `TCE`, `TRO`, and `QTT`
- support case management
- reporting platform concerns

Those belong to later roadmap phases after the transactional showcase is stable.
