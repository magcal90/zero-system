Canonical topic reference. Active and planned contracts are governed by `docs/contracts/events/event-catalog.yaml` using the naming rule in `docs/contracts/events/EVENT-GOVERNANCE.md`.

| Topic | Service | Type | Contract Examples |
| --- | --- | --- | --- |
| `zero.event.evt.v1` | `event` | `evt` | `race-opened` (active), `race-result-corrected` (planned) |
| `zero.wagering.evt.v1` | `wagering` | `evt` | `bet-placed` (active), `roll-bet-placed` (planned) |
| `zero.wagering.cmd.v1` | `wagering` | `cmd` | no active cross-service contracts in catalog |
| `zero.pool.evt.v1` | `pool` | `evt` | `bet-registered`, `pool-snapshot` |
| `zero.dividend.evt.v1` | `dividend` | `evt` | `dividend-declared` |
| `zero.settlement.evt.v1` | `settlement` | `evt` | `settlement-completed` |
| `zero.settlement.cmd.v1` | `settlement` | `cmd` | no active cross-service contracts in catalog |
| `zero.wallet.cmd.v1` | `wallet` | `cmd` | `wallet-debit-requested`, `wallet-credit-requested`, `wallet-refund-requested` |
| `zero.wallet.evt.v1` | `wallet` | `evt` | `wallet-debited`, `wallet-debit-failed`, `wallet-credited` (planned), `wallet-refunded` (planned) |
| `zero.orchestrator.evt.v1` | `orchestrator` | `evt` | `roll-bet-continued`, `roll-bet-completed` |
