# ADR-005 Retail vs Online Wagering Split

## Status
Accepted

## Context
Retail (cash terminals) and Online (account-based) have different needs.
Retail requires low-latency ticket issuance without Wallet integration.
Online requires full Wallet integration and Saga orchestration.

## Decision
- Split into two Wagering Services:
  1. **RetailWageringService**
     - Cash/agent terminals.
     - Validates races/pools, sends bets to Bet Pool.
     - Issues physical tickets.
     - No Wallet integration.
  2. **OnlineWageringService**
     - Web/mobile accounts.
     - Validates stake & value, runs Saga across Wallet + Bet Pool.
     - Issues digital tickets tied to account.
     - Supports Roll Bets, refunds, account statements.
- Both reuse common **Bet Calculator**.

## Consequences
- Clear separation of contexts.
- Retail = simpler, low-latency.
- Online = feature-rich, wallet-driven.
- Adds duplication of infrastructure but preserves clarity.
