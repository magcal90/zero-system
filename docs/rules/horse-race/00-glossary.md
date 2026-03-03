# Glossary (Horse Race Betting)

These terms are used throughout the rulebook and should be modelled explicitly (value objects / enums / policies) where appropriate.

## Core racing terms
- **Starter / Declared starter**: a horse that is officially declared to start in a race (affects whether a bet type is offered).
- **Non-starter**: a horse declared not to start (handling varies by bet type: refund vs favourite-substitution).
- **Bracket / Bracketed starters**: multiple horses grouped under a single **starter number**; some bet types allow betting on the **bracket number** rather than an individual horse.
- **Favourite ranking**: horses ranked by total stakes in a pool at betting close; ties broken by lower horse number in the race programme.
- **Dead Heat**: a tie for a placing (1st/2nd/3rd/4th); dividend calculations often split the net pool across the tied horses/combinations.
- **Insufficient finishers**: fewer horses finish than required for a bet type (often triggers refund/void or special handling).
- **Void race**: a race declared void by stewards; bet handling is typically refund/void (see Irregularities section + per-bet appendix).

## Betting constructs
- **Bet type (product / pool)**: e.g., WIN, PLA, FCT, PFT, TCE, TRO, QTT, QDO, DBL, DFC, DTR, TTR, SIXUP, ALUP, ROLL.
- **Selection / Combination**: a single distinct outcome combination within a bet type (e.g., exacta pair, trio triple, quartet permutation).
- **Unit bet**: the base stake unit defined per bet type.
- **Flexibet**: fractional unit betting (rulebook allows Singapore Pools to decide rounding policy per bet type).
- **Box betting**: choosing N runners; system expands into all valid permutations/combinations for that bet type.
- **Banker / Double-banker**: nominate 1 (or 2) runners that must appear in every expanded combination; remaining picks fill other positions.
- **System bet**: structured combination betting where the system expands selections per published combination counts (see combinations appendix).
- **Leg**: an ordered race within a multi-race bet (e.g., Double = 2 legs; Triple Trio = 3 legs).
- **Pool / Betting pool**: total stakes collected for a bet type for a race (or across legs).
- **Net pool**: pool after deductions (commission/levies) before dividend distribution.
- **Dividend**: payout per unit bet for a winning selection.
- **Unbacked selection**: a winning selection with no valid bets; triggers special handling (often jackpot/carry-forward).
- **Jackpot / Carry-forward**: net pool or part of it carried into future pool(s) when no winners or unbacked winners.
