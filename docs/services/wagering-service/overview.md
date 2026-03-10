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
- **Expected behavior (governance):** On pool rejection or timeout after wallet debit, issue wallet refund compensation.
  - Reference: [ADR-014](../../adr/ADR-014-resilience-and-error-handling-strategy.md) section "Compensation & Sagas".
- **Current implementation status:** Refund is triggered on explicit `betting.bet.rejected.v1`; no automated timeout compensator is implemented for sagas stuck in `POOL_REQUESTED`.
- **Planned handling:** Add timeout watcher/reconciler to issue `account.wallet.refund-requested.v1` idempotently and transition ticket/saga to terminal rejected state.
- **Interim operations:** Monitor stale `POOL_REQUESTED` sagas and run manual refund/recovery runbook.

### 2) Related cross-service resilience/governance items (tracked)
- **Settlement rectification activation:** Service doc describes corrected-result supersede/delta flows, but `race-result-corrected` remains `planned` in active catalog.
  - References: [SETTLEMENT-SERVICE.md](../SETTLEMENT-SERVICE.md), [event-catalog.yaml](../../contracts/events/event-catalog.yaml).
- **Wallet refunded/credited catalog activation:** `wallet-refunded` and `wallet-credited` are still cataloged as `planned`; downstream compensation/read-model usage should be revalidated during next governance pass.
  - Reference: [event-catalog.yaml](../../contracts/events/event-catalog.yaml).
