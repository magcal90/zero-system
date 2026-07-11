# Service Map

## Core Services

| Service | Primary Responsibility | Notes |
|---|---|---|
| `wagering-service` | place bets, compute stake, issue tickets | entry point for betting truth |
| `wallet-service` | balance and immutable ledger | owns debit, credit, refund, compensation |
| `pool-service` | bet acceptance into pools, pool totals, pool snapshots | authoritative pre-result pool state |
| `settlement-service` | dividends, matching, payouts, refunds | post-result financial processor |
| `event-service` | race and meeting lifecycle | owns close/result lifecycle |
| `event-info-service` | projections and query/read side | does not own write-side business truth |

## Supporting Capabilities And Consolidation State

Completed:

- resulting/dividend calculation inside `settlement-service`

Still planned:

- web publishing inside `event-info-service`
- file processing, data sync, and notification inside an `integration-service`

Source:

- `docs/plans/service-modularization-and-event-strategy-plan.md`

## Documentation Sources

Use these in this order:

1. `docs/services/<service>/overview.md` for canonical service-spec entry points.
2. `docs/design/services/` for supporting design notes and implementation depth.

The two areas overlap today. The reorganization recommendation is documented in:

- [10-documentation-reorganization-recommendations.md](10-documentation-reorganization-recommendations.md)
