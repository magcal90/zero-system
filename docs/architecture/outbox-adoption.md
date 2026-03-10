# Outbox Adoption Status

| Service | Command Responsibilities | Outbox Integration | Notes |
|---------|-------------------------|--------------------|-------|
| wagering-service | Bet placement | ✅ Implemented with `BetOutboxHelper` publishing bet lifecycle and wallet debit requests. | Saga-coordinated via `BetPlacementSaga`. |
| wallet-service | Wallet debit processing | ✅ Implemented with `WalletOutboxHelper` for debited/failed events. | Emits both success and failure events idempotently. |
| pool-service | Pool registration and pool lifecycle updates | ✅ Implemented with `OutboxPublishingPoolEventGateway` writing pool/bet events transactionally. | Debezium CDC owns Kafka publication; wagering remains the saga orchestrator. |
| settlement-service | Settlement workflows | ⬜ Not yet migrated. Review event emission paths in `settlement-service` for outbox adoption. |
| notification-service | Customer messaging | ⬜ Not yet migrated. Uses direct Kafka publishing; consider aligning with shared outbox when extending features. |
| data-sync-service | Cross-system sync | ⬜ Pending review. Determine if current change data capture path needs transactional outbox. |

Legend: ✅ Completed, ⬜ Pending.

Next steps:
- Prioritise settlement and notification services for the next wave of refactors.
- Reuse `common-infra` outbox primitives to keep consistency across services.
- Update this inventory as additional services adopt the shared pattern.
