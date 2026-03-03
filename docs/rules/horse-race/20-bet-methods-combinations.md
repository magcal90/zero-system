# Bet Methods & Combination Counts (Box / Banker / System)

Source: Rulebook Appendix “BET COMBINATIONS / SELECTIONS”.

This appendix defines how a customer's input selection expands into **N combinations** (individual bets).  
This is critical for:
- `BetCalculator` (numCombinations, total stake)
- validation limits (max combos)
- ticket display (expanded vs compressed representation)

## Authoritative excerpt (cleaned)

```
APPENDIX TO HORSE RACE BETTING GAME RULES – BET
COMBINATIONS / SELECTIONS

This Appendix sets out the number of combinations / selections (i.e. the number of
individual bets) available for box betting and banker betting for various bet types.

Forecast / Place Forecast

Number of Horses selected
Box
Banker
2
1
-
3
3
2
4
6
3
5
10
4
6
15
5
7
21
6
8
28
7
9
36
8
10
45
9
11
55
10
12
66
11

Horse Race Betting Game Rules

Tierce

Number of Horses selected
(n)
Box
Banker
Double Banker
3
6
2
-
4
24
6
2
5
60
12
3
6
120
20
4
7
210
30
5
8
336
42
6
9
504
56
7
10
720
72
8
11
990
90
9
12
1320
110
10

Formula for computing the above:

Box
n x (n-1) x (n-2)
Banker
(n-1) x (n-2)
Double Banker
(n-2)
Where n is the number of horses selected

Horse Race Betting Game Rules

Trio

Number of Horses selected
(n)
Box
Banker
Double Banker
3
1
-
-
4
4
3
2
5
10
6
3
6
20
10
4
7
35
15
5
8
56
21
6
9
84
28
7
10
120
36
8
11
165
45
9
12
220
55
10

Formula for computing the above:

Box
n x (n-1) x (n-2) divide by 6
Banker
(n-1) x (n-2) divide by 2
Double Banker
(n-2)
Where n is the number of horses selected

Horse Race Betting Game Rules

Quartet / Flexi-Quartet

Number of Horses selected
(n)
Box
Banker
Double Banker
4
24
6
2
5
120
24
6
6
360
60
12
7
840
120
20
8
1680
210
30
9
3024
336
42
10
5040
504
56
11
7920
720
72
12
11880
990
90

Formula for computing the above:

Box
n x (n-1) x (n-2) x (n-3)
Banker
(n-1) x (n-2) x (n-3)
Double Banker
(n-2) x (n-3)
Where n is the number of horses selected
```

## Domain implications
- Represent **bet input** separately from **expanded combinations**:
  - `BetRequestSelection` (what user keyed)
  - `ExpandedCombination` (what is actually pooled/settled)
- The expansion is deterministic given:
  - `BetType`
  - `BetMethod` (STRAIGHT / BOX / BANKER / DOUBLE_BANKER / SYSTEM)
  - selected runners and bankers
- Persist *both*:
  - compressed input (for customer UX and disputes)
  - expansion metadata: `numCombinations`, `expansionRuleVersion`, maybe a hash of expanded combos (auditable).
