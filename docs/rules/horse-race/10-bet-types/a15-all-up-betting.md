# All Up Betting (A15)

Source: `../../../external/rulebooks/horse-race-betting-game-rules.pdf` (Appendix A15)
RuleSetVersion: 2025-06-03
Status: EXTRACTED

## Key rule blocks (extracted)

### Bet Type
“All Up Betting” refers to the system of betting on the Win Betting,
Place Betting, Forecast Betting and Place Forecast betting pools where
you select a horse or hoses in races of your choice, and request Singapore
Pools to reinvest any

### Winning Selection
(not found)

### Unit Bet
(not found)

### Minimum starters / offering condition
(not found)

### Non-starter handling

In the event of any declaration(s) of non-starter in a race included in
a bet for All Up Betting, the bet on a non-starter in a one-leg
combination / selection will be

### Dead Heat handling
(not found)

### Insufficient finishers
(not found)

### Winnings / dividends
or refund on subsequent races and
selections in accordance with your irrevocable instructions and such
predetermined formula which we may determine from time to time. In
other words, a bet under All Up Betting is a single bet which
automatically reinvests your winnings from one race to another.

In event of
declaration(s)
of non-starter

In the event of any declaration(s) of non-starter in a race included in
a bet for All Up Betting, the bet on a non-starter in a one-leg
combination / selection will be

## Authoritative excerpt (cleaned)
> Keep this excerpt in sync with the PDF.

```
Appendix A15 - All Up Betting

Bet Type
“All Up Betting” refers to the system of betting on the Win Betting,
Place Betting, Forecast Betting and Place Forecast betting pools where
you select a horse or hoses in races of your choice, and request Singapore
Pools to reinvest any winnings or refund on subsequent races and
selections in accordance with your irrevocable instructions and such
predetermined formula which we may determine from time to time. In
other words, a bet under All Up Betting is a single bet which
automatically reinvests your winnings from one race to another.

In event of
declaration(s)
of non-starter

In the event of any declaration(s) of non-starter in a race included in
a bet for All Up Betting, the bet on a non-starter in a one-leg
combination / selection will be void and refunded, while the bet on
a non-starter in a multi-leg combination / selection will be carried
forward to the next leg.


In the event that the declaration(s) of non-starter results in there
being fewer than the minimum of starters required for the bet type,
that leg will be declared void.
Other
provisions

Singapore Pools may, at our sole and absolute discretion, limit the
amount of any winnings which may be carried forward and tendered
as a bet on the remaining subsequent races, which shall be binding
on you. You will have no right to claim from us any winnings in

Horse Race Betting Game Rules

respect of any part of the winnings so included in a bet as a result of
any such limitation as determined by us from time to time.


In All Up Betting, any winnings or refund on an All Up Betting bet
will only be paid after Singapore Pools has declared the results and
winnings of all the nominated races under the bet.


Singapore Pools may, at our sole and absolute discretion, determine
or revise the formula for All Up Betting and stipulate the number of
formulas to be offered for All Up Betting from time to time.
```

## Domain notes (what to model)
- Implement this bet type via `BetTypePolicy` keyed by `RuleSetVersion`.
- Treat bracket behaviour as part of `SelectionNormalizationPolicy` (since a bracket number may represent multiple horses).
- Ensure settlement covers: non-starters, dead heats, insufficient finishers, unbacked winners/jackpots (if specified).
