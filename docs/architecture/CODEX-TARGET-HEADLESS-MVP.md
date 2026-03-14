# Zero Project – Codex Target: Headless MVP

## Purpose
This document defines the **target state** that Codex should work toward for the current phase of the Zero Project.

It is not only a demo description.  
It is the **implementation goal** for the current coding phase.

The goal is to deliver a **headless core betting platform MVP** that proves the transactional backbone, event-driven reliability, settlement behavior, and observability of the system before customer-facing and operator-facing UIs are built.

---

## Codex Objective

Codex should work toward the following outcome:

> **Build a headless core betting platform MVP that can be demonstrated end-to-end through APIs, events, state changes, and diagnostic evidence.**

This means the current phase is successful when the backend platform can reliably prove the key business flows without depending on a web UI or operations portal.

---

## Target MVP Positioning

The current target is:

- **Headless MVP**
- **API-first MVP**
- **Core betting engine MVP**
- **Architecture validation MVP**
- **Bounded multi-product horse-racing MVP**

This is intentionally **not yet**:

- full customer product
- full operations platform
- full reporting platform
- full enterprise platform rollout

---

## What Codex Must Deliver in This Phase

Codex should focus on building and stabilizing the following capabilities.

### 1. Core transaction flow
The system must support:

- creating and opening a race
- activating the corresponding wagering pools
- accepting a valid bet
- rejecting an invalid or late bet
- debiting wallet for accepted bets
- registering the bet into the correct pool
- issuing a ticket for accepted bets
- publishing the relevant domain events

The current representative product set for the showcase is:

- `WIN`
- `PLA`
- `FCT`
- `PFT`
- `TCE`
- `TRO`
- `QTT`

### 2. Compensation behavior
The system must safely handle partial failure scenarios such as:

- wallet debit succeeds but pool registration fails
- downstream failure after an upstream success
- duplicate or retried messages
- idempotent recovery behavior

### 3. Settlement behavior
The system must support:

- race close and result publication
- dividend calculation and declaration
- settlement of winning bets
- settlement of losing bets
- refund scenarios where applicable
- wallet credit on successful payout

### 4. Event-driven reliability
The system must prove:

- Outbox pattern works
- Debezium publishes events reliably
- Kafka flow is healthy
- consumers handle retries safely
- duplicate processing is controlled

### 5. Traceability and diagnostics
The system must support investigation using:

- `traceId`
- `correlationId`
- `betId`
- `ticketId`
- `accountId`
- `walletTransactionId`
- `raceId`
- `poolId`

These identifiers should appear consistently in logs, events, and diagnostic flows.

### 6. Basic observability
The system must expose enough visibility to answer:

- is the platform healthy?
- was the race opened and resulted correctly?
- where did a bet fail?
- was the wallet debited?
- was the pool updated and dividend declared?
- was compensation triggered?
- was a ticket issued?
- was settlement completed?
- did the expected outcome hold for each showcase product?

---

## What Is Explicitly Out of Scope for This Phase

Codex should **not** treat these as current-phase deliverables unless specifically instructed:

- customer web app
- mobile app
- business operations portal
- reporting platform
- advanced IAM / RBAC flows
- support case management UI
- payment gateway integrations
- fraud / risk engine
- advanced analytics platform

These belong to later phases.

---

## Core MVP Business Scenarios Codex Must Support

The target MVP is considered meaningful only if these scenarios work.

| Scenario | Required Outcome |
|---|---|
| Race open and pool activation | Race and bounded set of product pools are ready for wagering and can be verified |
| Successful place bet | Wallet debited, bet accepted, ticket issued, events published for `WIN`, `PLA`, `FCT`, `PFT`, `TCE`, `TRO`, and `QTT` |
| Bet rejected after close | Bet rejected cleanly, no ticket issued, no inconsistent wallet movement |
| Resulting and dividend path | Race result produces product-appropriate dividend declarations that downstream services consume |
| Compensation flow | If wallet debit succeeded but bet acceptance failed, refund/compensation restores consistency |
| Winning settlement | Winning ticket is settled correctly and wallet is credited for each winning showcase product |
| Losing settlement | Losing ticket is settled correctly with final losing status for each losing showcase product |
| Troubleshooting by identifier | Engineers can trace the flow across services using correlation data |

---

## Codex Done Criteria

The current phase is done only when Codex can help produce a system with the following properties.

### Functional done criteria
- race open/result flow works end to end
- successful place-bet flow works end to end
- bounded showcase products `WIN`, `PLA`, `FCT`, `PFT`, `TCE`, `TRO`, and `QTT` are supported in the demo path
- rejected-bet flow works end to end
- dividend declaration works end to end
- compensation flow works end to end
- settlement flow works end to end
- ticket issuance works for accepted bets
- wallet state remains consistent after failure scenarios

### Technical done criteria
- service boundaries remain aligned with Clean Architecture and DDD
- event publication uses Outbox + Debezium + Kafka path
- consumers are idempotent or protected against unsafe duplicate effects
- error handling and retry behavior are defined
- correlation identifiers are propagated across key flows

### Operational done criteria
- logs are structured and searchable
- health endpoints are available
- basic metrics exist for service and flow monitoring
- Kafka / connector health can be checked
- failed scenarios can be diagnosed without guessing

### Demonstration done criteria
The platform can be demonstrated headlessly through:
- API or script execution
- emitted events
- resulting state changes
- logs and telemetry
- diagnostic evidence

The minimum supported verification/query surface for the demo is:
- ticket detail lookup
- pool detail / estimate lookup
- wallet balance and transaction history
- settlement lookup by pool or settlement identifier

Those queries must be sufficient to verify the bounded showcase set:
- `WIN`
- `PLA`
- `FCT`
- `PFT`
- `TCE`
- `TRO`
- `QTT`

---

## Codex Working Priorities

Codex should prioritize work in this order.

| Priority | Work Area | Why |
|---|---|---|
| 1 | End-to-end horse-racing lifecycle | The MVP showcase is multi-product bet placement through resulting and settlement |
| 2 | Compensation and consistency | Money and bet state must not drift |
| 3 | Event pipeline reliability | Architecture must be proven, not assumed |
| 4 | Traceability and diagnostics | A working platform must also be diagnosable |
| 5 | Basic observability | Health and troubleshooting are part of MVP quality |
| 6 | Minimal verification query surface | Demo evidence must be inspectable without extra tooling |

---

## Recommended Codex Workstreams

### Workstream A – Core domain and service correctness
Focus on:
- race lifecycle control
- bet acceptance rules for the bounded showcase set
- wallet transaction flow
- pool registration
- dividend calculation
- ticket issuance
- settlement logic

### Workstream B – Reliability and consistency
Focus on:
- saga flow correctness
- compensation behavior
- retry safety
- idempotency
- failure-state consistency

### Workstream C – Event backbone
Focus on:
- Outbox integration
- Debezium connector health
- Kafka publication and consumption
- event contract stability

### Workstream D – Diagnostics and observability
Focus on:
- structured logs
- correlation IDs
- health endpoints
- service metrics
- Kafka lag / connector checks
- bet traceability
- repeatable demo evidence capture

---

## How Codex Output Should Be Evaluated

Codex output in this phase should be judged mainly by:

- correctness
- reliability
- consistency
- horse-racing lifecycle completeness
- traceability
- diagnosability
- alignment with architecture boundaries

It should **not** be judged primarily by UI completeness.

---

## Preferred Demonstration Mode

Codex should work toward a system that can be demonstrated using:

- integration scripts
- API requests
- event inspection
- database or projection inspection
- logs filtered by correlation ID
- basic observability dashboards or status views

The preferred walkthrough is:
1. create/open race
2. activate the bounded set of product pools
3. place the representative showcase bets
4. verify wallet debit and ticket issuance per product
5. close/result race
6. verify dividend declarations across the bounded product set
7. verify settlement and wallet credit/final state across the bounded product set

This means the MVP is **presentable even when headless**.

---

## Minimum Evidence Codex Should Help Produce

For each critical scenario, Codex should help make it possible to show:

- request input
- response output
- correlation ID
- raceId and poolId for the demo run
- product type for each showcased ticket
- resulting bet status
- resulting ticket status
- resulting pool view
- dividend declaration
- wallet transaction effects
- emitted events
- final settlement outcome
- logs and diagnostic trail

---

## Target Narrative for the Current Phase

The current phase should be explained like this:

> The Zero Project current target is a headless MVP of the core betting platform. The purpose is to validate transaction integrity, event-driven architecture, compensation behavior, settlement logic, and observability before customer channels and operational portals are added.

For the current showcase, that means proving a complete horse-racing flow from bet placement through dividend declaration and settlement across a bounded representative product set: `WIN`, `PLA`, `FCT`, `PFT`, `TCE`, `TRO`, and `QTT`.

This should guide both coding decisions and demo preparation.

---

## Phase Boundary

### In scope now
- core betting services
- race lifecycle control
- wallet interaction
- pool registration
- dividend calculation
- settlement
- outbox / Debezium / Kafka reliability
- tracing and diagnostics
- basic observability
- repeatable headless demo/runbook
- bounded representative horse-race product coverage

### Later phase
- customer web channel
- operator portal
- account-wide bet history APIs
- full horse-race product breadth beyond the bounded showcase set
- reporting platform
- support tooling
- IAM hardening
- advanced operational controls

---

## Anti-Goals

Codex should avoid drifting into these anti-goals during the current phase:

- building polished UI before core reliability exists
- adding broad enterprise features before core flow is stable
- bypassing service boundaries for convenience
- directly coupling reporting concerns into transactional services
- hiding inconsistency behind demo-only shortcuts
- treating observability as optional

---

## Suggested Repository Location

Place this file at:

```text
docs/architecture/CODEX-TARGET-HEADLESS-MVP.md
```

---

## Suggested Companion Files

Useful companion files for Codex and repo governance:

- `docs/architecture/PHASED-IMPLEMENTATION-ROADMAP.md`
- `docs/architecture/MVP-BOUNDARY.md`
- `docs/demo/MVP-SCENARIO-CHECKLIST.md`
- `docs/architecture/LEVEL1-CONTEXT.md`
- `docs/architecture/LEVEL2-CONTAINERS.md`

---

## Final Instruction to Codex

Codex should treat this document as the **current-phase target definition**.

When choosing what to implement next, prefer work that moves the system closer to:

1. reliable end-to-end betting flow  
2. consistent failure compensation  
3. correct settlement behavior  
4. trustworthy event delivery  
5. effective troubleshooting and observability  

If a task does not materially improve one of those five areas, it is probably not part of the current MVP target.
