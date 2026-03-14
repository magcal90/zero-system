# ADR-004: Roll Bet Orchestration

## Status
Accepted

## Context
Roll Bets require winnings/refunds from one leg to become stake for the next leg.  
Wallet should only be debited once at the start, with final payout credited at the end.

## Decision
- Implement **Roll Bet Orchestrator** as a Kafka consumer service.
- Orchestrator subscribes to `leg.settled.v1` events using the canonical JSON envelope contract.
- If alive: computes new stake and places next leg bet via Wagering Service.
- Adopts **Option B**: internal stake carry-forward, not credited back to wallet until end.
- Publishes events: `RollBetContinued`, `RollBetCompleted`.

## Consequences
- Wallet simplified: single debit at start, single credit at end.
- Orchestrator maintains intermediate state.
- Easier customer experience (no interim wallet changes).
