# Domain And Business Truth

## Rule Authority

Authoritative rule interpretation lives under:

- `docs/rules/horse-race/`
- `docs/contracts/dividends/`
- `docs/rules/settlement/`
- `docs/test-vectors/`

The horse-race markdown files are developer-friendly extracts from the external
rulebook and must stay aligned with that source. The wiki summarizes them; it
does not replace them.

## MVP Bet Products

The currently important production-like correctness envelope includes:

- WIN
- PLACE
- FORECAST
- PLACE_FORECAST
- TIERCE
- TRIO
- QUARTET

Correctness work must preserve the documented distinction between:

- ordered exact finish types such as TIERCE and QUARTET
- unordered combinations such as FORECAST and TRIO where the governing rules say
  order does not matter

Source starting points:

- `docs/rules/horse-race/20-bet-methods-combinations.md`
- `docs/rules/horse-race/30-settlement-rule-primitives.md`
- `docs/rules/settlement/dividend-calculation-truth-table.md`
- `docs/contracts/finance-truth-report.schema.json`

## Cases That Matter

The current system intent includes production-like treatment for:

- clean race results
- scratch handling
- dead heat
- void or cancelled outcomes
- partial payouts or refunds where rules allow them

## Business Failures To Treat As Serious

Three failures deserve priority:

1. Wrong payout
2. Stuck saga
3. Stale projection

Those concerns shape the proof strategy, architecture choices, and runtime
readiness expectations described elsewhere in this wiki.
