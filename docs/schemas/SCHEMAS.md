# Event Schema Index

This catalog enumerates the Kafka event payload schemas and their associated envelope topics.
All events use the common envelope defined in [`event-envelope.schema.json`](event-envelope.schema.json).

| Event | Topic | Payload $id |
|-------|-------|-------------|
| RaceOpened | `event.race.opened.v1` | `https://schemas.zero-project.io/events/event.race.opened.v1.json` |
| BetPlaced | `betting.bet.placed.v1` | `https://schemas.zero-project.io/events/betting.bet.placed.v1.json` |
| WalletDebitRequested | `account.wallet.debit-requested.v1` | `https://schemas.zero-project.io/events/account.wallet.debit-requested.v1.json` |
| WalletDebited | `account.wallet.debited.v1` | `https://schemas.zero-project.io/events/account.wallet.debited.v1.json` |
| DividendDeclared | `betting.dividend.declared.v1` | `https://schemas.zero-project.io/events/betting.dividend.declared.v1.json` |

> Topics follow `{context}.{entity}.{eventType}.v{major}` and payload schema versions align with the major number present in the topic name.
