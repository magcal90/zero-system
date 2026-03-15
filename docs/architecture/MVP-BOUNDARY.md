# Zero Project – MVP Boundary

## Purpose
This document defines the **boundary of the current MVP phase** for the Zero Project.

Its purpose is to prevent scope drift and to make sure Codex, developers, and reviewers evaluate progress against the **correct target**.

The current MVP is a **headless core betting platform MVP**.

It is intended to validate the transactional backbone of the platform before customer channels, business operations portals, and broader enterprise capabilities are built.

---

## MVP Definition

The current MVP is successful when the Zero Project can prove, through backend flows and diagnostic evidence, that it can execute a complete **horse-racing wagering lifecycle** across a bounded set of representative bet products:

- create and open a race
- activate the matching pool
- accept valid bets
- reject invalid or late bets
- debit and refund wallet correctly
- register accepted bets into pools
- issue tickets for accepted bets
- close and result the race
- calculate dividends
- settle winning and losing bets correctly
- publish and consume events reliably
- support troubleshooting through logs, identifiers, and basic observability

The representative showcase products for the current MVP are:

- `WIN`
- `PLA`
- `FCT`
- `PFT`
- `TCE`
- `TRO`
- `QTT`

This MVP is **architecture-first** and **API-first**.

---

## In Scope Now

The following items are part of the **current MVP scope**.

| Area | In Scope | Notes |
|---|---|---|
| Core bet placement | Yes | Accept valid bets and reject invalid bets |
| Wallet debit/refund | Yes | Must keep money state consistent |
| Pool registration | Yes | Accepted bets must be registered correctly |
| Ticket issuance | Yes | Only for accepted bets |
| Representative horse-race bet types | Yes | The showcase covers `WIN`, `PLA`, `FCT`, `PFT`, `TCE`, `TRO`, and `QTT` |
| Race resulting | Yes | Race close and official result publication are part of the showcase |
| Dividend calculation | Yes | Declared dividends must bridge pool closure into settlement |
| Settlement | Yes | Winning, losing, and refund-related outcomes |
| Event backbone | Yes | Outbox + Debezium + Kafka path |
| Idempotency / retry safety | Yes | Avoid duplicate side effects |
| Correlation and traceability | Yes | IDs must flow through logs/events |
| Basic health endpoints | Yes | Service health must be visible |
| Structured logging | Yes | Needed for diagnosis |
| Basic metrics / diagnostics | Yes | Enough to troubleshoot core flows |
| Demo runbook and scripts | Yes | The showcase must be repeatable without hidden manual fixes |
| Minimal query endpoints for verification | Yes | Ticket, pool, wallet, and settlement state must be inspectable |
| Headless demo capability | Yes | MVP must be presentable without UI |

---

## Required Business Scenarios

These scenarios define the **minimum meaningful MVP**.

| Scenario | Mandatory | Expected Outcome |
|---|---|---|
| Race open and pool activation | Yes | Race and pool are ready before betting starts |
| Successful place bet across representative products | Yes | Bet accepted, wallet debited, ticket issued for `WIN`, `PLA`, `FCT`, `PFT`, `TCE`, `TRO`, and `QTT` |
| Rejected bet after race close | Yes | Bet rejected safely, no inconsistent state |
| Result and dividend publication | Yes | Official result drives product-appropriate dividend declaration for the closed pools |
| Compensation after downstream failure | Yes | Refund/compensation restores consistency |
| Winning settlement | Yes | Correct payout and final status for winning tickets by product |
| Losing settlement | Yes | Correct final losing status for losing tickets by product |
| Troubleshooting by correlation ID | Yes | Full lifecycle can be inspected |

If any of these scenarios do not work, the MVP is not complete.

---

## Required Technical Capabilities

The following are required to support the MVP scenarios.

| Capability | Required | Why |
|---|---|---|
| Clean service boundaries | Yes | Prevent architecture erosion |
| Clear command/event contracts | Yes | Support reliable integration |
| Durable event publication | Yes | Prove event-driven architecture works |
| Consumer retry handling | Yes | Prevent unsafe repeated effects |
| Idempotent processing | Yes | Required for consistency |
| Correlation ID propagation | Yes | Required for diagnosis |
| Failure handling strategy | Yes | Required for money and state safety |
| Basic observability instrumentation | Yes | Required to operate and debug |
| Repeatable demo execution path | Yes | Required to prove the same flow on demand |
| Verifiable read/query surface | Yes | Required to inspect ticket, pool, wallet, and settlement outcomes |

---

## Evidence Required for MVP Completion

The MVP should not be considered complete based only on code structure.  
It must also be provable through evidence.

For each core scenario, the team should be able to show:

- input request or command
- output response
- correlation ID
- race and pool identifiers used for the run
- relevant domain events
- resulting bet status
- resulting ticket status
- resulting pool state or estimate
- resulting dividend declaration
- wallet transaction effects
- final settlement result
- logs proving the lifecycle
- diagnostic output or metrics where relevant

Minimum supported verification surfaces for the current MVP:

- ticket detail lookup
- pool detail and estimate lookup
- settlement lookup by pool or settlement identifier
- wallet balance and wallet transaction history

For the bounded multi-product showcase, those surfaces must be sufficient to verify outcomes for:

- `WIN`
- `PLA`
- `FCT`
- `PFT`
- `TCE`
- `TRO`
- `QTT`

Unified account-history APIs, support dashboards, and customer channels are later-phase work.

---

## Explicitly Deferred

The following items are **not part of the current MVP**, unless separately approved.

| Area | Deferred | Reason |
|---|---|---|
| Customer web app | Yes | Belongs to next platform phase |
| Mobile app | Yes | Belongs to next platform phase |
| Business operations portal | Yes | Belongs to next platform phase |
| Reporting platform | Yes | Separate read/reporting phase |
| Advanced IAM / RBAC | Yes | Only minimum technical security now |
| Customer support case UI | Yes | Later operational tooling |
| Account-wide bet history API | Yes | Later customer/support read-model phase |
| Full rulebook/product coverage beyond the representative showcase set | Yes | Later expansion after the bounded MVP showcase is stable |
| Redis/in-memory acceleration for performance optimization | Yes | Planned as a post-MVP performance slice; core MVP remains DB/Kafka authoritative |
| Fraud / risk engine | Yes | Later enterprise maturity phase |
| Payment gateway integration | Yes | Later treasury/payment phase |
| Advanced analytics / warehouse | Yes | Later data platform phase |
| Campaign/content tooling | Yes | Not part of core MVP |
| Rich admin screens | Yes | Not required to validate core engine |
| UX polish | Yes | Headless MVP by design |

---

## Minimum Security Boundary for MVP

Although advanced IAM is deferred, the MVP still requires basic protection.

| Security Item | MVP Requirement |
|---|---|
| Internal API protection | Required |
| Secrets handled outside source code | Required |
| No hardcoded production-like credentials | Required |
| Administrative actions controlled in dev/test | Required |
| Audit-relevant identifiers retained in logs/events | Required |

This is not full IAM, but it avoids unsafe shortcuts.

---

## What “Done” Means for the Current MVP

The current MVP is done only when all of the following are true.

### Functional completion
- Horse-racing demo flow works end to end from race open through settlement
- Representative product coverage works for `WIN`, `PLA`, `FCT`, `PFT`, `TCE`, `TRO`, and `QTT`
- Place-bet happy path works end to end
- Rejection path works end to end
- Compensation path works end to end
- Settlement path works end to end

### Consistency completion
- Wallet and bet state remain consistent after failure scenarios
- Duplicate or retried events do not create unsafe duplicate outcomes

### Operational completion
- Services expose health
- Key events and states are traceable
- Failures can be diagnosed with logs and correlation IDs
- Event pipeline health can be inspected

### Demonstration completion
- The platform can be demonstrated headlessly using APIs/scripts and evidence
- The platform has a repeatable horse-racing showcase runbook
- The demo does not depend on hidden manual DB fixes or one-off shortcuts

---

## What Does Not Count as MVP Completion

The following do **not** by themselves mean MVP is complete:

- services compile
- unit tests exist
- individual APIs respond
- Kafka topics exist
- sample UI screens exist
- partial happy path works without failure handling
- flows work only with manual intervention

The MVP is only complete when the **end-to-end lifecycle is reliable and diagnosable**.

---

## Decision Rule for New Work

Use this rule before accepting new MVP-phase work:

> Does this task materially improve end-to-end bet flow correctness, consistency, settlement, event reliability, or troubleshooting?

If **yes**, it is probably in scope.  
If **no**, it is probably later-phase work.

---

## Scope Guardrails

To protect the MVP, the team should avoid:

- building UI before backend reliability exists
- adding broad enterprise modules before core scenarios are stable
- bypassing events or service boundaries for convenience
- adding reporting logic directly into transactional services
- using demo-only shortcuts that hide real consistency issues
- treating observability as optional

---

## Relationship to Other Roadmap Documents

This document works together with:

- `docs/architecture/CODEX-TARGET-HEADLESS-MVP.md`
- `docs/architecture/PHASED-IMPLEMENTATION-ROADMAP.md`

Their roles are:

| Document | Role |
|---|---|
| `CODEX-TARGET-HEADLESS-MVP.md` | defines what Codex should work toward |
| `MVP-BOUNDARY.md` | defines what is inside vs outside the current MVP |
| `PHASED-IMPLEMENTATION-ROADMAP.md` | defines what comes now, next, and later |

---

## Suggested Repository Location

Place this file at:

```text
docs/architecture/MVP-BOUNDARY.md
```

---

## Final Boundary Statement

The current Zero Project MVP is **not** the finished wagering platform.

It is the **headless core betting platform MVP** whose job is to prove:

- transaction integrity
- wallet consistency
- pool registration correctness
- dividend calculation correctness
- race resulting correctness
- settlement correctness
- event-driven reliability
- traceability and diagnosability

Everything else should be evaluated relative to that boundary.
