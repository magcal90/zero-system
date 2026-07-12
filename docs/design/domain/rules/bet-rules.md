# BET-RULES

This document defines the supported bet types and selection rules in the Zero Project horse racing system.

---

## 1. Pool Types

**Documented in this iteration**

- **WIN** – Select the horse that finishes 1st.
- **PLACE** – Select a horse to place (top 2 when 4–6 starters, top 3 when ≥7 starters).
- **FORECAST** – Select the 1st and 2nd finishers; order does not matter.
- **PLACE FORECAST** – Select any two of the top three finishers in any order.
- **TIERCE** – Select the 1st, 2nd, and 3rd finishers in exact order.
- **TRIO** – Select the 1st, 2nd, and 3rd finishers in any order.
- **QUARTET** – Select the 1st through 4th finishers in exact order.
- **QUADRO** – Select the 1st through 4th finishers in any order.
- **TRIPLE TRIO** – Select the top three finishers (any order) in three nominated legs.
- **ROLL** – Chain of WIN (and, where enabled, PLACE) bets across up to six legs with stake rollover.

## 1.1 Coverage Status

All A1-A16 bet types are documented in `docs/rules/horse-race/10-bet-types/`.

| Rulebook Appendix | Bet Type | Detail Doc |
|---|---|---|
| A1 | WIN | [`a1-win-betting.md`](../../../rules/horse-race/10-bet-types/a1-win-betting.md) |
| A2 | PLACE | [`a2-place-betting.md`](../../../rules/horse-race/10-bet-types/a2-place-betting.md) |
| A3 | EVENS & ODDS | [`a3-evens-and-odds-betting.md`](../../../rules/horse-race/10-bet-types/a3-evens-and-odds-betting.md) |
| A4 | FORECAST | [`a4-forecast-betting.md`](../../../rules/horse-race/10-bet-types/a4-forecast-betting.md) |
| A5 | PLACE FORECAST | [`a5-place-forecast-betting.md`](../../../rules/horse-race/10-bet-types/a5-place-forecast-betting.md) |
| A6 | TIERCE | [`a6-tierce-betting.md`](../../../rules/horse-race/10-bet-types/a6-tierce-betting.md) |
| A7 | TRIO | [`a7-trio-betting.md`](../../../rules/horse-race/10-bet-types/a7-trio-betting.md) |
| A8 | QUARTET | [`a8-quartet-betting.md`](../../../rules/horse-race/10-bet-types/a8-quartet-betting.md) |
| A9 | QUADRO | [`a9-quadro-betting.md`](../../../rules/horse-race/10-bet-types/a9-quadro-betting.md) |
| A10 | DOUBLE | [`a10-double-betting.md`](../../../rules/horse-race/10-bet-types/a10-double-betting.md) |
| A11 | DOUBLE FORECAST | [`a11-double-forecast-betting.md`](../../../rules/horse-race/10-bet-types/a11-double-forecast-betting.md) |
| A12 | DOUBLE TRIO | [`a12-double-trio-betting.md`](../../../rules/horse-race/10-bet-types/a12-double-trio-betting.md) |
| A13 | TRIPLE TRIO | [`a13-triple-trio-betting.md`](../../../rules/horse-race/10-bet-types/a13-triple-trio-betting.md) |
| A14 | SIX UP | [`a14-six-up-betting.md`](../../../rules/horse-race/10-bet-types/a14-six-up-betting.md) |
| A15 | ALL UP | [`a15-all-up-betting.md`](../../../rules/horse-race/10-bet-types/a15-all-up-betting.md) |
| A16 | ROLL | [`a16-roll-betting.md`](../../../rules/horse-race/10-bet-types/a16-roll-betting.md) |

---

## 2. Selection Methods

Selections can be structured in different ways:

- **SINGLE** – Direct selection of required runners (e.g., WIN on horse 5).
- **BOX** – Select multiple horses to cover all possible combinations (e.g., TRIO BOX 1-2-3 = all permutations of 1,2,3).
- **BANKER** – One or more “must finish” horses combined with others (e.g., TRIO 1#2-3-4 = horse 1 must place, others rotate).
- **DOUBLE BANKER** – Two fixed horses with additional rotating selections.
- **SYSTEM** – Full cover bets across multiple sets (e.g., TRIO SYSTEM 1-2-3/4-5-6/7-8-9).

---

## 3. Representation

- **displayString** – human-readable input format (e.g., `1#2-3-4`).
- **masks** – internal bitmap representation of selections (used for fast validation and settlement).
- **order** – applies to ordered pools (WIN, TIERCE, QUARTET).
- **expanded selection key** – canonical business key used for pool investment totals,
  approximate dividends, and winner matching. Original masks remain the audit/display
  representation, but business calculations use expanded keys.

### 3.1 Canonical Expansion Rules

Selections must be expanded into canonical simple combinations before pool
investment aggregation and settlement/resulting winner matching.

| Bet Type | Canonical Expansion | Key Shape | Winner Matching |
|---|---|---|---|
| WIN | one runner per combination | `WIN:1` | selected runner is 1st |
| PLACE | one runner per combination | `PLACE:1` | selected runner is in a paying place |
| FORECAST | unordered 2-runner sets | `FORECAST:1,2` | top two finishers in any order |
| PLACE FORECAST | unordered 2-runner sets | `PLACE_FORECAST:1,2` | any two paying-place finishers |
| TIERCE | ordered 3-runner sequences | `TIERCE:1-2-3` | exact 1st-2nd-3rd order |
| TRIO | unordered 3-runner sets | `TRIO:1,2,3` | top three finishers in any order |
| QUARTET | ordered 4-runner sequences | `QUARTET:1-2-3-4` | exact 1st-2nd-3rd-4th order |
| QUADRO | unordered 4-runner sets | `QUADRO:1,2,3,4` | top four finishers in any order |
| TRIPLE TRIO | three unordered trio legs | `TRIPLE_TRIO:1,2,3/4,5,6/7,8,9` | every live leg matches its trio set |
| ROLL | ordered leg sequence | `ROLL_WIN:L1:1/L2:3` | each leg wins before stake rolls forward |

Unordered keys must sort runner numbers ascending and use commas. Ordered keys
must preserve finishing/position order and use dashes. Hashes of aggregate masks
must not be used as authoritative pool total or settlement keys.

Examples:

- `FORECAST` with runners `1,2,3` expands to `FORECAST:1,2`,
  `FORECAST:1,3`, and `FORECAST:2,3`; result `2,1` matches
  `FORECAST:1,2`.
- `TIERCE` with runners `1,2,3` expands to `TIERCE:1-2-3` only.
- `TIERCE BOX` with runners `1,2,3` expands to all six ordered
  permutations.
- `QUARTET` with runners `1,2,3,4` expands to `QUARTET:1-2-3-4` only.
- `QUARTET BOX` expands to all ordered four-runner permutations.

For investment totals, each expanded combination receives
`totalStake / combinationsCount`. The pool gross total increases by the original
bet total once; per-selection investment totals receive the divided shares.

---

## 4. Game Rules by Bet Type


> **Reminder:** Every bet type obeys the same cost formula: `total stake = declared units × number of expanded combinations/permutations × unit value`. Boxed or banker bets therefore multiply the stake by the expansion count (e.g., a Tierce box on four runners yields 24 permutations, so a 5-unit wager costs 5 × 24 × $2 = $240).

> Monetary amounts, minimum starters, and pool policies mirror **Singapore Pools Horse Race Betting Game Rules** (effective 3 Jun 2025).
> Bracketed starters share a starter number; bets are evaluated against the starter number, not the individual horse.

### WIN
- **Winning selection**: pick the starter that finishes 1st. If a bracket wins, the starter number is the winner.
- **Unit bet**: `$5` per selection.
- **Minimum starters**: offered only when ≥4 starters remain. Scratches that drop the field below 4 void the pool.
- **Non-starters**: bets on scratched starters are refunded.
- **Dead heats**: divide the net pool equally across the tied winners, then by units on each winner. When bracketed starters tie with another horse, the bracket share covers all horses under that starter number.
- **Unbacked outcomes**: if the winner is unbacked, pay the pool on the next placed starter (2nd, then 3rd). If no backed runner remains, void and refund.
- **Insufficient finishers / void races**: no finishers or a steward-declared void → all stakes refunded.

### PLACE
- **Winning selection**: pick a starter that finishes in a paying place (top 2 when 4–6 starters; top 3 when ≥7).
- **Unit bet**: `$5` per selection.
- **Minimum starters**: ≥4 starters required for the pool to open; scratches dropping below 4 void the pool.
- **Non-starters**: bets on scratched starters are refunded.
- **Dead heats**: split the net pool into 2 or 3 equal place-shares depending on field size, then apply Singapore Pools’ fractions for tied placings (e.g., two-way tie for 1st splits that share ½ each; three-way tie splits ⅓ each). Bracketed starters use the shared starter number when allocating fractions.
- **Unbacked outcomes**: redistribute the affected place share(s) across remaining winning starters. If every winning starter is unbacked, void and refund.
- **Insufficient finishers**: if only one or two horses finish, treat all bets on those finishers as winners. No finishers → void and refund.
- **Void race**: all stakes refunded.

### FORECAST
- **Winning selection**: select the two starters that finish 1st and 2nd in any order.
- **Unit bet**: `$2` per combination.
- **Minimum starters**: ≥4 starters required.
- **Non-starters**: combinations containing a scratched starter are void and refunded. If scratches reduce the field below 4, void the pool.
- **Dead heats**: derive all valid 2-starter combinations from tied placings (e.g., two-way tie for 1st produces one combination; triple tie for 1st produces three). Split the net pool equally across all backed winning combinations and then by unit count. Apply bracket logic when ties involve bracketed starters.
- **Unbacked outcomes**: if the backed 1st/2nd combination is missing, fall back to (1st,3rd) then (2nd,3rd). If none are backed, void and refund.
- **Insufficient finishers / void race**: one finisher → pay any bets containing that finisher; no finisher or void race → refund.

### PLACE FORECAST
- **Winning selection**: select any two of the starters that finish 1st, 2nd, or 3rd (order agnostic).
- **Unit bet**: `$2` per combination.
- **Minimum starters**: ≥7 starters required. Scratches that reduce the field below 7 void the pool.
- **Non-starters**: combinations containing a scratched starter are void and refunded.
- **Dead heats**: enumerate all qualifying two-starter combinations from tied placings and allocate the net pool using Singapore Pools’ published fractions (e.g., two-way tie for 2nd → each affected combination receives ⅓ of the pool; three-way tie for 2nd → each receives ⅙ of the pool). Implementation must load the exact fractional table from Appendix A5.
- **Unbacked outcomes**: redistribute the pool across backed winning combinations. If none exist, void and refund.
- **Insufficient finishers / void race**: treat surviving finishers as winners (two finishers → that pair wins; one finisher → combinations containing it win). No finishers or void race → refund.

### Jackpot carry-forward money treatment

For jackpot-supported products below, carry-forward money is already net of the
source pool's deductions. Commission / takeout applies to new betting turnover
only; incoming jackpot is added to the receiving product's available dividend
pool and is not commissioned again. Declared added money is added according to
the product rule and is not customer betting turnover.

### TIERCE
- **Winning selection**: select the 1st, 2nd, and 3rd finishers in exact order.
- **Unit bet**: `$2` per combination.
- **Minimum starters**: ≥4 starters required; pool voided if scratches drop below 4.
- **Non-starters**: combinations containing scratched starters are void and refunded.
- **Dead heats**: expand all ordered permutations consistent with the tie (e.g., two-way tie for 1st with a unique 3rd produces two ordered winners). Split the net pool equally across backed winning permutations, then by unit count.
- **Unbacked outcomes**: carry the entire net pool forward as a Tierce jackpot for the next meeting (unless Singapore Pools specifies otherwise).
- **Insufficient finishers / void race**: fewer than 3 finishers or a void race → refund.

### TRIO
- **Winning selection**: select the 1st, 2nd, and 3rd finishers in any order.
- **Unit bet**: `$2` per combination.
- **Minimum starters**: ≥4 starters required.
- **Non-starters**: combinations containing a scratched starter are void and refunded. Pool voids if the field drops below 4.
- **Dead heats**: enumerate all 3-horse sets compatible with the tied placings and split the pool equally across backed sets (then by unit count).
- **Unbacked outcomes**: carry the net pool forward as a Trio jackpot when no winning combination is backed.
- **Insufficient finishers**: two finishers → bets covering both finishers win; one finisher → bets including that starter win; zero finishers → refund.
- **Void race**: all stakes refunded.

### QUARTET
- **Winning selection**: select the 1st through 4th finishers in exact order.
- **Unit bet**: `$2` per combination.
- **Minimum starters**: ≥4 starters required; pool voids if scratches drop below 4.
- **Non-starters**: combinations involving scratched starters are void and refunded.
- **Dead heats**: generate all ordered permutations consistent with the tied placings and split the net pool equally across backed permutations (then by unit count).
- **Unbacked outcomes**: carry the net pool forward as a Quartet jackpot when no winning combination is backed.
- **Insufficient finishers / void race**: fewer than 4 finishers or a void race → refund.

### QUADRO
- **Winning selection**: select the 1st through 4th finishers in any order.
- **Unit bet**: `$2` per combination.
- **Minimum starters**: ≥6 starters required. Scratches reducing the field below 6 void the pool.
- **Non-starters**: combinations containing scratched starters are void and refunded.
- **Dead heats**: enumerate all 4-horse sets compatible with the dead-heat placings and allocate the net pool in equal shares across backed sets (then by unit count).
- **Unbacked outcomes**: carry the net pool forward as a Quadro jackpot when no winning combination is backed.
- **Insufficient finishers**: treat remaining finishers as valid winners (3 finishers → bets including the top three win; 2 finishers → bets including top two win; 1 finisher → bets including it win). No finishers → refund.
- **Void race**: all stakes refunded.

### TRIPLE TRIO
- **Winning selection**: select the 1st, 2nd, and 3rd finishers (any order) in each of three nominated legs.
- **Unit bet**: `$2` per combination.
- **Minimum starters**: each leg requires ≥4 starters. If all three legs fall below four starters the pool is not offered. If one or two legs fall below the threshold, treat the remaining leg(s) per Singapore Pools rules (e.g., two void legs → remaining leg resolves the pool).
- **Non-starters**: no refunds. Each scratched selection is replaced by the next available favourite ranking for that leg. If substitutions cannot maintain ≥4 starters in a leg, that leg becomes void as per the official rules.
- **Dead heats**: derive all qualifying three-runner sets for affected legs and split the net pool equally across backed multi-leg combinations (then by unit count).
- **Unbacked outcomes**: divide the pool among backed winning combinations; if none are backed, carry the net pool forward as a Triple Trio jackpot.
- **Insufficient finishers / void legs**: follow Appendix A13 — jackpots are withheld when a leg has <3 finishers, and surviving legs determine winners. If all three legs void or finishers drop below thresholds, refund.

### ROLL
- **Winning selection**: sequence of WIN bets (Roll Win) — Place legs (Roll Place) are supported only when explicitly enabled. Players may nominate up to six successive races.
- **Unit bet**: `$5` per roll sequence, regardless of the number of legs selected.
- **Leg limits**: winnings from each leg are converted into unit stakes for the next leg. Failure to win any leg stops the sequence with no further payouts.
- **Payout calculation**: stake × dividend for leg 1 converts to fractional unit count for leg 2; repeat per leg until the sequence completes. All legs must produce declared dividends before a Roll Win payoff is made.
- **Non-starters / void legs**: refunds on a leg (scratch, abandonment, void) are rolled forward to the next available leg. If every remaining leg is refunded, pay only the confirmed winnings from completed legs.

## 4.1 Scratch Policy Summary

- **Single-leg bet types**: scratched selections are void and refunded. This includes Win, Place, Forecast-family, Tierce, Trio, Quartet, and Quadro products.
- **Multi-leg bet types**: scratched selections are not auto-refunded by default.
  - Triple Trio and other favourite-substitution products replace the scratched selection with the next available favourite for that leg.
  - Roll-style products carry the refunded leg value forward to the next eligible leg instead of paying out immediately.
- **Field-size safeguards still apply**: if scratches reduce the field below the minimum required starters, the affected pool or leg is voided according to the product rules above.
- **Scope**: inherits minimum-starter and dividend rules from the underlying pool (Win or Place).

---

## 5. Settlement Logic (High-Level)

- **WIN** → `mask == winningMask`
- **PLACE** → `(mask & placeMask) != 0`
- **FORECAST** → any order of the top two finishers
- **PLACE FORECAST** → any order of two finishers within the top three
- **TRIO** → any order of top 3
- **TIERCE** → exact order of top 3
- **QUADRO** → any order of top 4
- **QUARTET** → exact order of top 4
- **TRIPLE TRIO** → every leg must resolve to the selected top-three sets (any order per leg)
- **ROLL BETS** → winnings/refunds from one WIN pool roll into the next WIN (or Place) leg
- **BANKER / DOUBLE BANKER** → banker horse(s) must be in winning set
- **SYSTEM** → expand into multiple valid combinations


## 6. Worked Examples

- **Place Forecast – Two-Horse Dead Heat for 2nd**
  Result: Horse 4 (1st), Horses 6 & 7 (dead heat for 2nd), Horse 9 (3rd).
  Winning combinations: `(4,6)`, `(4,7)`, `(6,7)`.
  Pool split: each backed combination receives `1/3` of the net pool per Appendix A5 and `place-forecast-dead-heat.yaml`. Example: S$300k net pool → S$100k allocated to each combination, then divided by the combination’s unit bet count.

- **Roll Win – Two Legs**
  Unit stake S$5 on Horse 3 (Leg 1) and Horse 8 (Leg 2).
  Leg 1 dividend = S$14 → winnings convert to `14 / 5 = 2.8` unit stakes for Leg 2.
  Leg 2 dividend = S$21 → payout `2.8 × 21 = S$58.80`. If Leg 2 is refunded, the S$14 from Leg 1 rolls forward to the next configured leg per `legLimits` and `winningsRollForward`.

- **Triple Trio – Insufficient Finishers**
  Leg 1 finishes normally, Leg 2 has only two finishers, Leg 3 completes.
  Rule: jackpot portion is withheld (carried forward) and bets selecting the podium set in Legs 1 and 3 remain valid winners. Validation consumes `minStarters.perLeg` and `insufficientFinishers.perLeg` to enforce this.
