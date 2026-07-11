# Core Runtime Flows

## Place Bet

Target operating model:

1. Client enters through a public API surface.
2. Wagering validates the request and computes the decision inputs.
3. Wagering gets immediate funding and pool-acceptance decisions synchronously.
4. Wagering issues the ticket.
5. Durable facts are stored through outbox and published by Debezium.
6. Event Info and integration-side consumers react asynchronously.

This keeps the customer decision path immediate while preserving durable
cross-service facts after the decision completes.

Primary source:

- `docs/plans/service-modularization-and-event-strategy-plan.md`
- `docs/usecases/UC-001-PlaceBet.md`

## Race Result And Settlement

Target flow:

1. Event publishes the result lifecycle fact.
2. Pool has finalized the relevant pool snapshot.
3. Settlement consumes the result fact.
4. Resulting logic computes dividends from final pool state.
5. Settlement applies dividends to accepted bets.
6. Durable settlement facts and wallet credit requests are published through
   outbox.
7. Wallet posts credits.
8. Event Info and downstream integration update their derived views.

This preserves the Pool/Settlement boundary while keeping settlement
operationally complete.

## Projection And Web Publishing

Event Info consumes domain events, updates read-side projections, serves query
APIs, and can trigger same-deployable web publishing. That web publishing
capability does not need to be a separate business truth owner.

## Integration Concerns

Notification, downstream sync, and external feed processing are integration
responsibilities. They may react to events, but they should not own betting
truth or mutate core state except through published interfaces.

