# Specification Index (SPEC-INDEX)

## Bet
Docs: BET-RULES.md, bet.yaml
Owned by: Wagering Service

## BetSelection
Docs: BET-RULES.md, betSelection.yaml
Owned by: Wagering Service
Representation: **Four unsigned 64-bit hex bitmasks (`0x`-prefixed) for placings 1–4.**
- WIN/PLACE use only `place1`.
- FORECAST/Place Forecast use `place1` and `place2`.
- TIERCE/TRIO use `place1..place3`.
- QUARTET/QUADRO use all four.
- Pool and Settlement calculations must use canonical expanded selection keys,
  not aggregate-mask hashes. Unordered products use sorted comma keys
  (`FORECAST:1,2`, `TRIO:1,2,3`); ordered products preserve order with dash
  keys (`TIERCE:1-2-3`, `QUARTET:1-2-3-4`).

## Ticket
Docs: BET-RULES.md, bet.yaml
Owned by: Wagering + Account Sale Service

## Race
Docs: race-state.md, event-schema.md
Owned by: Event Service

## Pool
Docs: BET-RULES.md, event-schema.md
Owned by: Bet Pool Service

## Account
Docs: account.yaml
Owned by: Account Sale Service

## Wallet
Docs: wallet.yaml, transaction.yaml
Owned by: Wallet Service

## Settlement
Docs: settle-seq.md, BET-RULES.md
Owned by: Settlement Service
