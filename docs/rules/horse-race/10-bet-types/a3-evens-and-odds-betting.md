# Evens and Odds Betting (A3)

Source: `../../../external/rulebooks/horse-race-betting-game-rules.pdf` (Appendix A3)
RuleSetVersion: 2025-06-03
Status: EXTRACTED

## Key rule blocks (extracted)

### Bet Type
“Evens and Odds Betting” refers to the type of betting where you have
to select the parity of the saddle cloth number (otherwise known as the
horse number) of the horse that wins a race. The “parity” of a saddle
cloth number indicates whether it is an even number or an odd number.
In other words, you’re placing a bet on whether the number of the horse
which placed 1st in the race is odd or even.

### Winning Selection
will be Odds. If the saddle cloth number
of the first placed horse is an even number, then the winning selection
will be Evens.

### Unit Bet
The unit bet for Even and Odds Betting is $10.

### Minimum starters / offering condition
before bet
type is offered
 In the event of there being fewer than four (4) starters in a race, Evens
and Odds Betting will not be offered for the race.

 In the event of there being four (4) or more starters but only one of
which has a saddle cloth number being an even or odd number, Evens
and Odds Betting shall not be offered for the race.

### Non-starter handling
 In the event of any declaration(s) of non-starter, your bets will not be
refunded unless such non-starter(s) results in the situation mentioned
below.

 In the event that the declaration(s) of non-starter results in there
being fewer than four (4) starters in the race, this bet type will cease
to be offered for the race, and all bets placed for this bet type will
be

### Dead Heat handling
In the event of a Dead Heat for the 1st place between 2 or more horses
which have saddle cloth number being all even numbers or being all odd

Horse Race Betting Game Rules

numbers, the net betting pool for Evens and Odds Betting will be paid
out to bets on even numbers or odd numbers respectively.

For example, if horses No. 2 and 4 tied for the 1st place, the net betting
pool for Evens and Odds Betting shall be paid out to bets on even
numbers.

In the event of a Dead Heat for the 1st place between a horse or horses
which have saddle cloth number being even numbers and a horse(s)
which have saddle cloth numbers being odd numbers, all bets for Evens
and Odds Betting will be

### Insufficient finishers
(not found)

### Winnings / dividends
 The net betting pool for Evens and Odds Betting (i.e. after deduction
of taxes and commission) shall be divided by the number of unit bets
on the winning selection.

 For example, if Horse No. 3 comes in first in the race, the net betting
pool for Evens and Odds Betting will be divided by the number of
unit bets on odds.

Unbacked by
Bets
In the event that only horses which have saddle cloth numbers being even
numbers are backed by bets, or only horses which have saddle cloth
numbers being odd numbers are backed by bets, all bets for Evens and
Odds Betting will be

## Authoritative excerpt (cleaned)
> Keep this excerpt in sync with the PDF.

```
Appendix A3 - Evens and Odds Betting

Bet Type
“Evens and Odds Betting” refers to the type of betting where you have
to select the parity of the saddle cloth number (otherwise known as the
horse number) of the horse that wins a race. The “parity” of a saddle
cloth number indicates whether it is an even number or an odd number.
In other words, you’re placing a bet on whether the number of the horse
which placed 1st in the race is odd or even.
Winning
Selection
 If the saddle cloth number of the first placed horse is an odd number,
then the winning selection will be Odds. If the saddle cloth number
of the first placed horse is an even number, then the winning selection
will be Evens.
Unit Bet
The unit bet for Even and Odds Betting is $10.
Minimum No.
of Starters
before bet
type is offered
 In the event of there being fewer than four (4) starters in a race, Evens
and Odds Betting will not be offered for the race.

 In the event of there being four (4) or more starters but only one of
which has a saddle cloth number being an even or odd number, Evens
and Odds Betting shall not be offered for the race.

In event of
declaration(s)
of non-starter

 In the event of any declaration(s) of non-starter, your bets will not be
refunded unless such non-starter(s) results in the situation mentioned
below.

 In the event that the declaration(s) of non-starter results in there
being fewer than four (4) starters in the race, this bet type will cease
to be offered for the race, and all bets placed for this bet type will
be void and refunded.
Dead Heat
In the event of a Dead Heat for the 1st place between 2 or more horses
which have saddle cloth number being all even numbers or being all odd

Horse Race Betting Game Rules

numbers, the net betting pool for Evens and Odds Betting will be paid
out to bets on even numbers or odd numbers respectively.

For example, if horses No. 2 and 4 tied for the 1st place, the net betting
pool for Evens and Odds Betting shall be paid out to bets on even
numbers.

In the event of a Dead Heat for the 1st place between a horse or horses
which have saddle cloth number being even numbers and a horse(s)
which have saddle cloth numbers being odd numbers, all bets for Evens
and Odds Betting will be void and refunded.

For example, if horses No. 1 and 2 tied for the first place, all bets for
Evens and Odds Betting will be void and refunded.

Distribution
of Winnings
 The net betting pool for Evens and Odds Betting (i.e. after deduction
of taxes and commission) shall be divided by the number of unit bets
on the winning selection.

 For example, if Horse No. 3 comes in first in the race, the net betting
pool for Evens and Odds Betting will be divided by the number of
unit bets on odds.

Unbacked by
Bets
In the event that only horses which have saddle cloth numbers being even
numbers are backed by bets, or only horses which have saddle cloth
numbers being odd numbers are backed by bets, all bets for Evens and
Odds Betting will be void and refunded.

Insufficient
finishers
Should there be no finisher, all bets for Evens and Odds Betting will be
void and refunded.

Void Races
Should the race be declared void, all bets for Evens and Odds Betting
will be void and refunded.

Horse Race Betting Game Rules
```

## Domain notes (what to model)
- Implement this bet type via `BetTypePolicy` keyed by `RuleSetVersion`.
- Treat bracket behaviour as part of `SelectionNormalizationPolicy` (since a bracket number may represent multiple horses).
- Ensure settlement covers: non-starters, dead heats, insufficient finishers, unbacked winners/jackpots (if specified).
