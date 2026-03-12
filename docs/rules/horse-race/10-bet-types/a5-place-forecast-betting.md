# Place Forecast Betting (A5)

Source: `../../../external/rulebooks/horse-race-betting-game-rules.pdf` (Appendix A5)
RuleSetVersion: 2025-06-03
Status: NORMALIZED

## Normalized Rule Summary (Draft)

### Winning Selection
- Select any two of the top three finishers in any order.
- Example winners for finishers `(4, 8, 10)`: `(4,8)`, `(4,10)`, `(8,10)`.

### Unit Bet
- Unit bet is `$2`.

### Minimum starters
- Place Forecast is offered only when `starters >= 7`.

### Non-starter
- Any combination containing a non-starter is void and refunded.
- If non-starters reduce the field below 7 starters, all Place Forecast bets are void and refunded.

### Dead heat
- Allocate the net pool according to the Appendix A5 fractions reproduced in the authoritative excerpt below.
- Verified fraction rows from the excerpt:
  - 2-horse dead heat for 1st: `1st+1st = 1/3`; `1st+3rd = 1/3` for each of the 2 winning combinations.
  - 3-horse dead heat for 1st: `1st+1st = 1/3` for each of the 3 winning combinations.
  - 2-horse dead heat for 2nd: `1st+2nd = 1/3` for each of the 2 winning combinations; `2nd+2nd = 1/3`.
  - 3-horse dead heat for 2nd: `1st+2nd = 1/6` for each of the 3 winning combinations; `2nd+2nd = 1/6` for each of the 3 winning combinations.
  - 2-horse dead heat for 3rd: `1st+2nd = 1/3`; `1st+3rd = 2/15` for each of the 2 winning combinations; `2nd+3rd = 2/15` for each of the 2 winning combinations; `3rd+3rd = 2/15`.
  - 3-horse dead heat for 3rd: `1st+2nd = 1/3`; `1st+3rd = 2/27` for each of the 3 winning combinations; `2nd+3rd = 2/27` for each of the 3 winning combinations; `3rd+3rd = 2/27` for each of the 3 winning combinations.
- For any dead-heat scenario not explicitly tabulated, derive the winning combinations using the same Appendix A5 principles.

### Insufficient finishers
- 2 finishers: bets selecting both finishers are winners.
- 1 finisher: bets containing the finisher are winners.
- 0 finishers: all Place Forecast bets are void and refunded.
- Verified wording from Appendix A5: the 2-finisher rule applies only to bets selecting both finishers, the 1-finisher rule applies to any bet containing that finisher, and the 0-finisher case voids and refunds the race.

### Winnings
- Net pool is allocated to backed winning combinations, then divided by unit bets on each winning combination.
- If one or more winning combinations are backed, only those backed winning combinations share the net pool.
- If all winning combinations are unbacked, all bets are void and refunded.

## Acceptance Criteria Stubs
- Given a race with 7+ starters, when customer selects two horses from top three finishers, then the bet resolves as a winner.
- Given a non-starter in the selection, when bet is settled, then the affected combination is refunded.
- Given a dead-heat case listed in Appendix A5, when dividends are calculated, then allocation matches the official fraction table.
- Given only one finisher, when settlement runs, then bets containing that finisher are winners.

## Authoritative excerpt (cleaned)
> Keep this excerpt in sync with the PDF.

```
Appendix A5 - Place Forecast Betting

Bet Type
 “Place Forecast Betting” refers to the type of betting where you
have to select any 2 of the 3 horses that placed 1st, 2nd or 3rd in the
race in any finishing order.
Winning
Selection
 The winning combination / selection is the selection of any 2 of the
3 horses placed 1st, 2nd or 3rd in any finishing order.

 For example, if horses no. 4, 8 and 10 came in 1st, 2nd and 3rd in the
race respectively, the winning combinations / selections for Place
Forecast Betting will be:
Horses no. 4 and 10
Horses no. 4 and 8
Horses no. 8 and 10


This is subject to the provisions on declaration(s) of non-starter,
Dead Heat (under Distribution of Winnings), insufficient finishers
and void races below.
Unit Bet
The unit bet for Place Forecast Betting is $2.
Minimum No.
of Starters
before bet
type is offered
In the event of there being fewer than seven (7) starters in a race, Place
Forecast Betting will not be offered for the race.

In event of
declaration(s)
of non-starter

 In the event of any declaration(s) of non-starter of one or more
horses from the race, such bets which include the non-starter
selection in the combination / selection will be void and refunded.

 In the event that the declaration(s) of non-starter results in there
being fewer than seven (7) starters in the race, this bet type will
cease to be offered for the race, and all bets placed for this bet type
will be void and refunded.
Dead Heat
 In the event of a Dead Heat, the net betting pool for Place Forecast
Betting will be allocated to the winning combinations / selections as
set out below:
 Winning
Combinations
/ Selections
2 horse Dead
Heat for 1st place
3 horse Dead
Heat for 1st
place
1st place and
1st place
1/3
1/3 for each of the
3 winning
combinations /
selections
1st place and
3rd place
1/3 for each of the
2 winning
combinations /
selections
N.A.

Horse Race Betting Game Rules

Winning
Combinations
2 horse Dead
Heat for 2nd
place
3 horse Dead
Heat for 2nd
place
1st place and
2nd place
1/3 for each of the
2 winning
combinations /
selections
1/6 for each of the
3 winning
combinations /
selections
2nd place and
2nd place
1/3
1/6 each of the 3
winning
combinations /
selections

Winning
Combinations
2 horse Dead
Heat for 3rd
place
3 horse Dead
Heat for 3rd
place
1st place and
2nd place
1/3
1/3
1st place and
3rd place
2/15 for each of
the 2 winning
combinations /
selections
2/27 for each of
the 3 winning
combinations /
selections
2nd place and
3rd place
2/15 for each of
the 2 winning
combinations /
selections
2/27 for each of
the 3 winning
combinations /
selections
3rd place and
3rd place
2/15
2/27 for each of
the 3 winning
combinations /
selections

 In the event of a Dead Heat scenario not provided for above, the
various winning combinations / selections shall be derived based on
the principles for deriving the winning combinations / selections set
out above.
Distribution
of Winnings
 The net betting pool for Place Forecast Betting (i.e. after deduction
of the taxes and commission) shall be divided into as many equal
portions as there are winning combinations / selections which are
backed by bets, and each equal portion of the divided net betting pool
shall be further sub-divided by the number of unit bets received for
that winning selection. You will be entitled to claim this sub-divided
amount per unit bet placed as winnings if you have a winning
selection.

 For example, in the example given at the section on “Winning
Selection” above, assuming the net betting pool for Place Forecast
Betting is S$300,000, this will be divided into 3 equal parts

Horse Race Betting Game Rules

(assuming bets were placed for all 3 winning combinations /
selections). For each of the 3 winning combinations / selections, the
divided part of the net betting pool of S$100,000 will be sub-divided
by the number of unit bets for each particular winning combination /
selection. Assuming that there were 1,000 such unit bets placed, and
you had placed 2 unit bets, you are entitled to claim winnings of
S$200 for each winning combination / selection.

Unbacked by
Bets
In the event that a winning combination / selection is unbacked by bets,
the winning combinations / selections which are backed will share the
net betting pool for Place Forecast Betting. If all winning combinations /
selections are unbacked, all bets for Place Forecast Betting for the race
will be void and refunded.

Insufficient
finishers
 Should there be only 2 finishers in the race, the bets for Place
Forecast Betting which have selected the 2 finishers will be deemed
a winning selection.

 Should there only be 1 finisher in the race, all bets for Place Forecast
Betting which contain the finisher as one of the selections will be
deemed a winning selection

 Should there be no finisher, all bets for Forecast Betting for the race
will be void and refunded.

Void Races
Should the race be declared void, all bets for Place Forecast Betting for
the race will be void and refunded.

Horse Race Betting Game Rules
```

## Domain notes (what to model)
- Implement this bet type via `BetTypePolicy` keyed by `RuleSetVersion`.
- Treat bracket behaviour as part of `SelectionNormalizationPolicy` (since a bracket number may represent multiple horses).
- Ensure settlement covers: non-starters, dead heats, insufficient finishers, unbacked winners/jackpots (if specified).
