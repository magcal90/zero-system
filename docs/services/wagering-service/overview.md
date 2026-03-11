# wagering-service Overview

## Responsibilities
- Own wagering-service business capabilities within Zero System.
- Maintain compatibility with canonical contracts and schemas.

## APIs
- Canonical API catalog: [OpenAPI specs](../../specs/openapi/README.md)
- [WAGERING-SERVICE.md](../../design/services/WAGERING-SERVICE.md)

## Events Produced
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).

## Events Consumed
- See [event-catalog.yaml](../../contracts/events/event-catalog.yaml).

## Data Stores
- Refer to service implementation and [database design notes](../../design/data/database.md).

## Operational Notes
- Follow [EVENT-GOVERNANCE.md](../../contracts/events/EVENT-GOVERNANCE.md) and [GOVERNANCE.md](../../GOVERNANCE.md).

## Planned Hardening Gaps

### 1) PlaceBet timeout compensation after wallet debit
- **Expected behavior (governance):** On pool rejection after wallet debit, issue wallet refund compensation. For timeout cases after debit, reconcile replay-vs-refund first so accepted bets stuck in DLQ or downstream consumption are not refunded incorrectly.
  - Reference: [ADR-014](../../adr/ADR-014-resilience-and-error-handling-strategy.md) section "Compensation & Sagas".
- **Current implementation status:** Refund is triggered on explicit `betting.bet.rejected.v1`; no automated timeout compensator is implemented for sagas stuck in `POOL_REQUESTED`.
- **Hardening direction:** Add a timeout watcher/reconciler that first distinguishes replay-safe stuck accepts from genuine reject/timeout cases. Automatic refund is unsafe when the pool has already accepted the bet and the acceptance event is only stuck in DLQ or downstream consumption.
- **Interim operations:** Monitor stale `POOL_REQUESTED` sagas with [`scripts/reconcile_pool_requested_sagas.sh`](../../../scripts/reconcile_pool_requested_sagas.sh) and use replay-first recovery for debited bets whose pool request is no longer pending. Only issue a manual refund after explicit reject evidence or after replay/trace rules out an accepted-bet path.

### 2) Related cross-service resilience/governance items (tracked)
- **Settlement rectification activation:** corrected-result contracts are now active in the event catalog; runtime activation still depends on the documented rectification prerequisites and recovery flow.
  - References: [SETTLEMENT-SERVICE.md](../SETTLEMENT-SERVICE.md), [event-catalog.yaml](../../contracts/events/event-catalog.yaml).
