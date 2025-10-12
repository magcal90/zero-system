| Topic                | Publisher           | Key Payloads                                    | Consumers                                                                 |
| -------------------- | ------------------- | ----------------------------------------------- | ------------------------------------------------------------------------- |
| `race.events`        | Event Service       | `RaceOpened`, `RaceClosed`, `RaceResultPublished` | Pool Service, Dividend Service, Event Info Service, Notification Service, Observability |
| `bet.events`         | Wagering Service    | `BetPlaced`, `BetCancelled`                     | Pool Service, Event Info Service, Logging                                 |
| `pool.events`        | Pool Service        | `PoolSnapshot`, `BetSettled`, `PoolLocked`      | Dividend Service, Settlement Service, Event Info Service, Notification Service |
| `dividend.events`    | Dividend Service    | `DividendDeclared`                              | Settlement Service, Event Info Service, Logging                           |
| `settlement.events`  | Settlement Service  | `SettlementCompleted`                           | Wallet Service, Pool Service, Event Info Service, Logging                 |
| `wallet.events`      | Wallet Service      | `WalletDebited`, `WalletCredited`, `WalletRefunded` | Wagering Service, Settlement Service, Event Info Service, Logging        |
| `notification.events`| Notification Service| `UserAlert`, `AdminAlert`                       | Event Info Service, Monitoring, Audit                                     |
