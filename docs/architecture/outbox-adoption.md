# Outbox Adoption Status

Target rule:
- Every service that emits integration events must use the CDC Debezium outbox standard from [ADR-018](../adr/ADR-018-cdc-outbox-standard.md).
- The canonical outbox table is `outbox_event`.
- Direct Kafka publication and legacy service-specific outbox variants are transitional only and should be retired.

| Service | Command Responsibilities | Outbox Integration | Notes |
|---------|-------------------------|--------------------|-------|
| event-service | Race lifecycle and race result publication | ✅ Active CDC Debezium outbox using `outbox_event` and local connector wiring. | Included in the current INT-001 local runtime checks. |
| wagering-service | Bet placement | ✅ Active CDC Debezium outbox using `outbox_event` and local connector wiring. | Included in the current INT-001 local runtime checks. |
| wallet-service | Wallet debit processing | ✅ Active CDC Debezium outbox using `outbox_event` and local connector wiring. | Included in the current INT-001 local runtime checks. |
| pool-service | Pool registration and pool lifecycle updates | ✅ Active CDC Debezium outbox using `outbox_event` and local connector wiring. | Included in the current INT-001 local runtime checks. |
| dividend-service | Dividend declaration and payout inputs | ✅ Active CDC Debezium outbox using `outbox_event` and local connector wiring. | Included in the current INT-001 local runtime checks. |
| settlement-service | Settlement workflows | ✅ Active CDC Debezium outbox using `outbox_event` and local connector wiring. | Included in the current INT-001 local runtime checks. |
| notification-service | Customer messaging | ✅ CDC Debezium outbox implemented using `outbox_event`; connector is defined but not active in the current local runtime. | Not part of the current INT-001/local demo stack. |
| orchestrator-service | Roll-bet workflow progression events | ✅ CDC Debezium outbox implemented using `outbox_event`; connector is defined for dedicated orchestrator runtime proof. | Not part of the current INT-001/local demo stack. |
| infrastructure/data-sync | Shared data movement scaffold | N/A | This is an infrastructure module scaffold, not a live deployable service emitter. |

Legend: ✅ Active CDC Debezium outbox, ⬜ Pending.

Next steps:
- Keep `event-service`, `wagering-service`, `pool-service`, `dividend-service`, `wallet-service`, and `settlement-service` on the same `outbox_event` table contract and Debezium connector model.
- Extend active local runtime coverage to migrated emitters such as `notification-service` and `orchestrator-service` when they are added to the compose/demo stack.
- Remove or archive legacy `outbox_message` artifacts once no service depends on them.
