# Data Model And Persistence Truth

## Ownership Principle

Each bounded context owns its own persistence truth.

- Wallet owns balances and ledger truth.
- Pool owns acceptance totals and pool snapshot truth.
- Settlement owns dividend and payout application truth.
- Event owns race lifecycle truth.

No service should read or mutate another service's database tables directly.

## Selection Representation

Selection persistence and matching have become correctness-critical. The current
direction favors canonicalized selection references and bitmask-based storage
where efficient matching matters.

Read first:

- `docs/adr/ADR-006-Bitmask-Selections.md`
- `docs/architecture/DATA-MODELS.md`
- `docs/rules/horse-race/20-bet-methods-combinations.md`

## Why This Matters

Selection breakdown is not merely presentation data. It supports:

- approximate dividend display
- pool investment aggregation
- winner matching
- settlement correctness

Any persistence redesign in this area needs to preserve those use cases while
remaining queryable at production scale.

## Financial Persistence Truth

For payout confidence, read:

- `docs/contracts/finance-truth-report.schema.json`
- `docs/rules/settlement/dividend-calculation-truth-table.md`
- `docs/rules/settlement/settlement-state-machine.md`

The finance truth report is the bridge between runtime flow and downstream
reporting confidence.

