# Settlement Rule Primitives (cross-cutting)

This file is a **design aid**: it identifies rule dimensions that must be modelled as explicit policies.

## Rule dimensions you must model
1. **Eligibility**: minimum starters required for offering a bet type (per race / per leg).
2. **Non-starter handling**: refund vs favourite-substitution vs other bet-type-specific effects.
3. **Dead heat dividend**: how the net pool is split and how dividends are computed for tied placings.
4. **Insufficient finishers**: refunds/voids or reduced-order settlement.
5. **Unbacked winning selection**: jackpot/carry-forward behaviour.
6. **Rounding policy**: per bet type (and possibly per flexibet) as configured.

## Coverage matrix (presence of rules in each Bet Type appendix)

| Appendix | Bet Type | Unit Bet (excerpt) | Non-starter rules | Dead Heat rules | Insufficient finishers | Winnings/Dividend |
|---|---|---|---|---|---|---|
| A 13 | Triple Trio Betting | The unit bet for Triple Trio Betting is $2. | YES | YES | YES | YES |
| A1 | Win Betting | The unit bet for Win Betting is $5. | YES | YES | YES | YES |
| A10 | Double Betting | The unit bet for Double Betting is $2. | YES | YES | YES | YES |
| A11 | Double Forecast Betting | The unit bet for Double Forecast Betting is $2. | YES | YES | YES | YES |
| A12 | Double Trio Betting | The unit bet for Double Trio Betting is $2. | YES | YES | YES | YES |
| A14 | Six Up Betting | The unit bet for Six Up Betting is $2. | YES | YES | YES | YES |
| A15 | All Up Betting |  | YES | NO | NO | YES |
| A16 | Roll Betting | , the | NO | NO | NO | YES |
| A2 | Place Betting | The unit bet for Place Betting is $5. | YES | YES | YES | YES |
| A3 | Evens and Odds Betting | The unit bet for Even and Odds Betting is $10. | YES | YES | NO | YES |
| A4 | Forecast Betting | The unit bet for Forecast Betting is $2. | YES | YES | YES | YES |
| A5 | Place Forecast Betting | The unit bet for Place Forecast Betting is $2. | YES | YES | YES | YES |
| A6 | Tierce Betting | The unit bet for Tierce Betting is $2. | YES | YES | YES | YES |
| A7 | Trio Betting | The unit bet for Trio Betting is $2. | YES | YES | YES | YES |
| A8 | Quartet Betting | The unit bet for Quartet Betting is $2. | YES | YES | YES | YES |
| A9 | Quadro Betting | The unit bet for Quadro Betting is $2. | YES | YES | YES | YES |


## Modelling recommendation
Create an interface per dimension and implement per bet type:

- `EligibilityPolicy`
- `NonStarterPolicy`
- `DeadHeatPolicy`
- `InsufficientFinisherPolicy`
- `UnbackedWinnerPolicy`
- `DividendRoundingPolicy`

Bind policies via `RuleSetVersion` so historical bets settle under the rule version effective at placement time.
