# Spec Contract Conflict Review (2026-03-07)

Scope reviewed: ADRs, event catalog/governance, OpenAPI specs, protobuf contracts, and service docs under `docs/`.

## Confirmed Contract Conflicts

1. ADR-010 topic format conflicts with event governance/catalog.
   - ADR-010 requires `zero.<service>.<type>.<vN>` with `<type> = cmd|evt|pub` (`docs/adr/ADR-010-Message-Delivery-Guarantees.md:28-32`).
   - Event governance defines `zero.<service>.<event>.v<schemaVersion>` (`docs/contracts/events/EVENT-GOVERNANCE.md:11`).
   - Catalog topics follow event-name style (for example `zero.event.race-opened.v1`) and not `cmd|evt|pub` (`docs/contracts/events/event-catalog.yaml:8`).

2. ADR-010 allowed service tokens conflict with active catalog topics.
   - ADR-010 service list includes `wallet|wagering|pool|settlement|eventinfo|notification|orchestrator|fileproc|webpub` (`docs/adr/ADR-010-Message-Delivery-Guarantees.md:29`).
   - Catalog uses `zero.event...` and `zero.dividend...` (`docs/contracts/events/event-catalog.yaml:8`, `docs/contracts/events/event-catalog.yaml:40`), where `event` and `dividend` are not in that ADR list.

3. Envelope field contract conflicts between event governance and JSON schema (historical; resolved by protobuf-only envelope).
   - Governance says required envelope fields are `eventId`, `occurredAt`, `producer`, `schemaName`, `schemaVersion` (`docs/contracts/events/EVENT-GOVERNANCE.md:20-26`).
   - Canonical envelope contract is now protobuf: `common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto`.

4. gRPC/proto source-of-truth conflicts within ADR-007 and docs.
   - ADR-007 context says `docs/schemas/grpc` proto is single source of truth (`docs/adr/ADR-007-gRPC-Service-Contracts.md:9`).
   - Same ADR decision says canonical interfaces are in `common-proto` (`docs/adr/ADR-007-gRPC-Service-Contracts.md:14`).
   - `docs/schemas/grpc/README.md` also says authoritative `.proto` now live in `common-proto/src/main/proto` (`docs/schemas/grpc/README.md:3`).

5. ADR-001 references `zero-proto`, but repository source-of-truth is `common-proto`.
   - ADR-001 says protobuf source is `zero-proto` (`docs/adr/ADR-001-Events-And-Outbox.md:19`).
   - Current documented authoritative location is `common-proto/src/main/proto` (`docs/schemas/grpc/README.md:3`).

6. Roll-bet event naming conflicts across ADR/service docs/event catalog.
   - ADR-004 publishes `RollBetContinued`, `MultiLegBetCompleted` (`docs/adr/ADR-004-RollBet-Orchestration.md:15`).
   - Orchestrator service doc topics also use `MultiLegBetCompleted` (`docs/services/WORKFLOW-ORCHESTRATOR-SERVICE.md:19`).
   - Event catalog contract uses `roll-bet-completed` (`docs/contracts/events/event-catalog.yaml:109-114`).

7. Service docs define wallet/notification event names that conflict with proto and catalog naming.
   - Wallet service doc outputs include `WalletCreditCompleted`, `WalletRefundCompleted`, `WalletTransactionFailed` (`docs/services/WALLET-SERVICE.md:25-28`).
   - Wallet proto contracts define `WalletCredited`, `WalletRefunded`, `WalletDebitFailed`, etc. (`common-proto/src/main/proto/com/zero/events/wallet/v1/WalletCredited.proto:12`, `common-proto/src/main/proto/com/zero/events/wallet/v1/WalletRefunded.proto:12`, `common-proto/src/main/proto/com/zero/events/wallet/v1/WalletDebitFailed.proto:11`).
   - Notification service doc consumes `WalletRefundCompleted` (`docs/services/NOTIFICATION-SERVICE.md:13`), which is not present in current wallet proto contract names above.

8. Event/settlement/dividend service topic contracts conflict with catalog naming conventions.
   - Event service doc uses topics like `race.opened.v1`, `race.closed.v1`, `race.result.published.v1` (`docs/services/EVENT-SERVICE.md:72-74`).
   - Settlement service doc uses topics like `wallet.credit.requested.v1`, `rollbet.leg.settled.v1` (`docs/services/SETTLEMENT-SERVICE.md:24-25`, `docs/services/SETTLEMENT-SERVICE.md:99-100`).
   - Dividend service doc uses `dividend.declared.v1` style (`docs/services/DIVIDEND-SERVICE.md:28-30`).
   - Catalog uses canonical `zero.<service>.<event>.v1` names (for example `zero.settlement.wallet-credit-requested.v1`) (`docs/contracts/events/event-catalog.yaml:80`).

9. Service API docs conflict with canonical OpenAPI path contracts.
   - Wallet service doc lists `/wallets/{walletId}` and `/wallets/{walletId}/transactions` (`docs/services/WALLET-SERVICE.md:42-43`).
   - Wallet OpenAPI defines `/api/v1/wallets/{walletId}` and `/api/v1/wallets/{walletId}/transactions` (`docs/specs/openapi/wallet-service.openapi.yaml:8`, `docs/specs/openapi/wallet-service.openapi.yaml:30`).
   - Settlement service doc lists `/api/settlements/{poolId}` and `/api/tickets/{ticketId}/settlement` (`docs/services/SETTLEMENT-SERVICE.md:88-89`), while OpenAPI defines `/api/v1/settlements/pools/{poolId}` and `/api/v1/settlements/{settlementId}` (`docs/specs/openapi/settlement-service.openapi.yaml:8`, `docs/specs/openapi/settlement-service.openapi.yaml:25`).

10. Event Info service declares GraphQL/SSE contract surface not represented in canonical OpenAPI set.
    - Service doc declares GraphQL queries and SSE endpoints `/sse/races/{raceId}` and `/sse/tickets/{accountId}` (`docs/services/EVENT-INFO-SERVICE.md:28-32`).
    - Event-info OpenAPI includes only REST race endpoints (`docs/specs/openapi/event-info-service.openapi.yaml:8`, `docs/specs/openapi/event-info-service.openapi.yaml:41`).

## Notes

- This review intentionally records only explicit disagreements between existing artifacts.
- No new contract names or payload shapes were introduced in this document.
