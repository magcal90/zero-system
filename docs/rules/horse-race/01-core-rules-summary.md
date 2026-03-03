# Core Rules Summary (for domain design)

This file summarizes the *non-product-specific* rules that shape system-wide domain design.

## Objective (Rulebook §1)
- Singapore Pools offers horse race betting; customers stake on race outcomes, and winnings are paid based on declared dividends.

## Key definitions (Rulebook §2)
- **Favourite ranking** is based on stakes in the pool at betting close; ties resolved by lower horse number.
- **Brackets / bracketed starters**: multiple horses may share a starter number; some bet types allow betting on the starter number instead of individual horses.
- **Legs**: multi-race bets are structured into ordered legs (races); leg ordering affects settlement orchestration.

## How betting pools and winnings work (Rulebook §4 highlights)
- Winnings are computed from declared **dividend × stake units**.
- **Rounding policy is configurable by Singapore Pools**: winnings may be declared in multiples of S$1 (rounded down to nearest dollar) or fractions, depending on bet type / configuration.  
  ⇒ **Domain implication**: model `RoundingPolicy` as a versioned, configurable rule, not hard-coded.

## Irregularities / void races (Rulebook §5)
- Races may be declared void; handling is referenced in product appendices and general rules.  
  ⇒ **Domain implication**: treat void/abandonment as race lifecycle events that trigger compensations/refunds and/or pool rollovers.

## General notes for system design
- Many rules are **bet-type-specific** (non-starter handling, dead heat, insufficient finishers, unbacked winners).  
  ⇒ implement as `BetTypePolicy` plugins keyed by `(betType, ruleSetVersion)`.
