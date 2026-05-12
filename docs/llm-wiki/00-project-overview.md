# Project Overview

## Current Mission

Zero Project must prove a working horse-racing wagering platform that supports
end-to-end wagering operations with production-like correctness across:

- bet placement
- wallet debit and credit
- pool aggregation
- event projection
- race resulting
- settlement
- downstream finance/reporting evidence

The immediate quality bar is not “more services” or “more docs.” It is
correctness, runtime stability, and proof that end-to-end flows are real rather
than hardcoded.

## Current System Identity

Zero is:

- domain-driven
- event-driven
- contract-governed
- microservice-oriented, with selective future modularization
- built around Kafka + Outbox + Debezium for durable cross-service facts

Use these sources first:

- `docs/architecture/ARCHITECTURE.md`
- `docs/GOVERNANCE.md`
- `docs/plans/service-modularization-and-event-strategy-plan.md`

## What “Correct” Means Now

Current MVP confidence should emphasize:

- all in-scope bet types proving real E2E flow
- payout correctness, including non-trivial rule paths
- no stuck sagas beyond accepted thresholds
- no stale read projections beyond accepted thresholds
- wallet reconciliation that finance/reporting can trust
- readiness checks that use real data flow, not synthetic shortcuts

Supporting plans:

- `docs/plans/ENGINEERING-DEBT-COMPLEXITY-6W-PLAN.md`
- `docs/deployment/HORSE-RACING-MVP-EVIDENCE-CHECKLIST.md`
- `docs/deployment/MVP2-READINESS-099.md`

## Recommended Reading Order

1. [01-domain-and-business-truth.md](01-domain-and-business-truth.md)
2. [02-architecture-and-bounded-contexts.md](02-architecture-and-bounded-contexts.md)
3. [04-core-runtime-flows.md](04-core-runtime-flows.md)
4. [07-testing-certification-and-evidence.md](07-testing-certification-and-evidence.md)

