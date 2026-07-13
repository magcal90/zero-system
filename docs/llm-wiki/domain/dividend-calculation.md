# Dividend Calculation

## Current Scope

Zero MVP supports `LOCAL_CALCULATED` dividends only.

The dividend engine derives dividends from local accepted bet records, local
race results, local pool deductions, and the active rounding policy. It must not
depend on Excel, Apache POI, host-declared dividends, STC dividends, imported
official dividends, or commingling concepts.

Canonical source:

- `docs/design/domain/rules/settlement-formulas.md`
- `docs/contracts/dividends/ROUNDING-POLICY.md`

## Rule source hierarchy

1. Tote scheme / official game rules
   - Canonical source for product rules.
   - Authoritative for bet type definitions, winning selection derivation, dead
     heat behavior, unbacked selection behavior, jackpot / carry-forward,
     refund, insufficient finishers, void races, and product-specific
     exceptions.
2. Dividend calculation spreadsheet
   - Worked examples / golden-master style validation aid.
   - Useful for checking calculation examples, fraction, subsidy/top-up, and
     settlement totals.
   - Must not override the tote scheme.
   - If spreadsheet behavior appears to conflict with the tote scheme, raise an
     open question and follow the tote scheme unless business explicitly
     confirms otherwise.
3. LLM-wiki / project documentation
   - Engineering interpretation of the tote scheme for Zero.
   - Translates legal/business rules into domain language.
   - Must cite or refer back to the tote scheme section when documenting complex
     behavior.
4. Test fixtures
   - Executable examples derived from the tote scheme and reviewed spreadsheet
     cases.
   - Fixtures should mention which rule or spreadsheet scenario they represent.
5. Production code
   - Implementation of the documented rules.
   - Must not invent rules not found in the tote scheme or approved
     documentation.

## Inputs

- accepted bet records
- bet type / pool type
- race result
- stake / unit / selection
- refund / voided bet markers
- commission / takeout rate
- rounding policy
- optional local minimum-dividend policy

## Derived Values

- `grossInvestment = sum of accepted stake for the pool`
- `refundAmount = sum of refunded / voided stake`
- `netInvestment = grossInvestment - refundAmount`
- `takeoutAmount = netInvestment * takeoutRate`
- `netPool = netInvestment - takeoutAmount`
- `winningUnits = sum of units on the winning selection`
- `allocatedNetPool = netPool * finalPayoutAllocationWeight`
- `rawDividend = allocatedNetPool / winningUnits`
- `declaredDividend = rawDividend after dividend rounding / truncation policy`
- `dividendPayable = declaredDividend * winningUnits`
- `fraction = allocatedNetPool - dividendPayable`, when allocation covers payable
- `subsidyOrTopUp = dividendPayable - allocatedNetPool`, only when a local minimum-dividend rule makes payable exceed allocation

In normal local-calculated cases, `subsidyOrTopUp` is zero.

## Pool Aliases

| Business label | Domain pool type |
|---|---|
| `WIN` | `WIN` |
| `SHW` / `PLA` | `PLACE` |
| `QU` / `FCT` | `FORECAST` |
| `OMN` / `PFT` | `PLACE_FORECAST` |
| `TRI` / `TCE` | `TIERCE` |
| `TRO` | `TRIO` |
| `QTT` | `QUARTET` |
| `QDO` | `QUADRO` |
| `TTR` | `TRIPLE_TRIO` |

## Winning Selection Rules

- `WIN`: runner at position 1.
- `PLACE`: place-winning runners, normally first three placing positions for current MVP vectors.
- `FORECAST`: unordered pair formed by first two finishers.
- `PLACE_FORECAST`: unordered place-forecast pairs among place-winning runners.
- `TIERCE`: exact ordered sequence of first three finishers.

## Allocation Rules

The dividend calculator consumes `finalPayoutAllocationWeight`, not raw
dead-heat allocation.

Terms:

- `theoreticalWinningSelection`: selection derived from race result and product
  rule; it remains a winning selection even if unbacked.
- `backedWinningSelection`: theoretical winning selection with winning units
  greater than zero.
- `unbackedWinningSelection`: theoretical winning selection with zero winning
  units; displayed in results but excluded from payout allocation.
- `theoreticalAllocationWeight`: initial weight from race result and product
  rule, including dead-heat rules.
- `finalPayoutAllocationWeight`: weight after backed/unbacked resolution and
  product-specific re-normalisation.

Backed/unbacked status is evaluated at selection level. For `WIN` and `PLACE`,
that selection is usually a horse / starter number. For `FORECAST`,
`PLACE_FORECAST`, `TIERCE`, `TRIO`, `QUARTET`, and `QUADRO`, the selection is a
combination.

General process:

1. Resolve theoretical winning selections from the race result.
2. Resolve theoretical allocation weights from the product rule, including
   dead-heat rules.
3. Determine backed status for each winning selection or winning combination.
4. Resolve unbacked selections according to the product-specific unbacked rule
   for payout purposes.
5. Re-normalise applicable allocation among remaining backed winners where the
   product rule says backed winners share the pool.
6. Calculate dividend from `finalPayoutAllocationWeight`.

Do not remove unbacked winning selections from displayed results. Display all
theoretical winning selections:

| Selection | Theoretical allocation | Backed units | Final payout allocation | Declared dividend | Payable | Status |
|---|---:|---:|---:|---:|---:|---|
| Horse 1 | `1/2` | `10` | `1` | calculated | calculated | `PAYABLE` |
| Horse 2 | `1/2` | `0` | `0` | `0` | `0` | `UNBACKED` |

For `unbackedWinningSelection`, result output keeps the selection visible with
`status = UNBACKED`, `winningUnits = 0`, `finalPayoutAllocationWeight = 0`,
`declaredDividend = 0`, and `dividendPayable = 0`.

- `WIN`: full net pool to the winning horse selection.
- `PLACE`: net pool split across place-winning selections by the active place allocation rule; simple MVP vectors use equal allocation by place slot.
- `FORECAST`: net pool to backed winning forecast selection(s).
- `PLACE_FORECAST`: net pool across backed winning place-forecast combinations.
- `TIERCE`: net pool to backed exact-order winning tierce selection(s).

## Unbacked Product Outcomes

Fallback / redistribution / void-refund products:

- `WIN`
- `PLACE` / `SHW` / `PLA`
- `FORECAST` / `QU` / `FCT`
- `PLACE_FORECAST` / `OMN` / `PFT`

Jackpot / carry-forward target products:

- `TIERCE` / `TCE` / `TRI`
- `TRIO` / `TRO`
- `QUARTET` / `QTT`
- `QUADRO` / `QDO`
- `DOUBLE_TRIO`
- `TRIPLE_TRIO` / `TTR`

Current Zero LOCAL_CALCULATED implementation phase has active jackpot coverage
for `TIERCE` / `TCE`, `TRIO` / `TRO`, and `QUARTET` / `QTT`. `QUADRO` / `QDO`,
`DOUBLE_TRIO` / `DTR`, and `TRIPLE_TRIO` / `TTR` are intentionally deferred.
They remain jackpot-supported under the tote scheme, but must be treated as
unsupported / pending before implementation rather than silently settled as
WIN / PLACE / FCT / PFT-style void/refund products.

Tote scheme Clause 3.14 routes jackpot carry-forward to the same bet type in the
next scheduled race in the same meeting. If the meeting has ended, it carries to
the next scheduled race in the same zone. If the meeting/zone is outside the
scheme table, Singapore Pools announces / determines the target.

The carried-forward amount is the eligible net betting pool, plus declared added
money / jackpot addition where that forms part of the net pool, less any amount
already payable if the product rule allows partial payout to backed winning
combinations. It is not gross investment, not refunded stake, not dividend
payable, and not void/refund.

### Jackpot Commission Treatment

Commission applies to new betting turnover only. Incoming jackpot /
carry-forward money is already net of the source-race commission and must not be
commissioned again.

For the source race:

```text
commissionBase =
    grossInvestment
  - refundAmount

commission =
    commissionBase * commissionRate

currentRaceNetPool =
    commissionBase
  - commission

carriedForwardAmount =
    currentRaceNetPool
  + declaredAddedMoney
  + incomingCarryForwardAmount
```

For the receiving race:

```text
commissionBase =
    grossInvestment
  - refundAmount

commission =
    commissionBase * commissionRate

currentRaceNetPool =
    commissionBase
  - commission

availableDividendPool =
    currentRaceNetPool
  + incomingCarryForwardAmount
  + declaredAddedMoney
```

Dividend calculation uses `availableDividendPool`. Do not calculate commission
from:

```text
grossInvestment
+ incomingCarryForwardAmount
+ declaredAddedMoney
```

Commission applies only to:

```text
grossInvestment - refundAmount
```

Declared added money is added to the distributable / carry-forward pool
according to the product rule; it is not customer betting turnover.

Terminology:

- `currentRaceNetPool`: the net pool created from the current race's new betting
  turnover after refund and commission
- `incomingCarryForwardAmount`: jackpot money already netted in a previous race
- `availableDividendPool`: the amount available either for payout or for further
  carry-forward
- `carriedForwardAmount`: the amount leaving this race as jackpot when no backed
  payable winning combination exists

Example:

```text
Race 1 grossInvestment = 10000
Race 1 commissionRate = 25%
Race 1 currentRaceNetPool = 7500
unbacked TCE carriedForwardAmount = 7500

Race 2 grossInvestment = 8000
Race 2 commissionRate = 25%
Race 2 currentRaceNetPool = 6000
Race 2 incomingCarryForwardAmount = 7500
Race 2 availableDividendPool = 13500

If winning units = 15:
rawDividend = 13500 / 15 = 900
```

Do not deduct another 25% from the `7500` incoming jackpot. If a legacy finance
/ accounting policy explicitly treats incoming jackpot as commissionable again,
that is a business override and must be documented separately. The default Zero
interpretation follows the tote-scheme wording that the net betting pool is
carried forward.

Design guidance:

- `PoolMoney` / `PoolFinancials` should expose `grossInvestment`,
  `refundAmount`, `commissionBase`, `commission`, `currentRaceNetPool`,
  `incomingCarryForwardAmount`, `declaredAddedMoney`, and
  `availableDividendPool`.
- `CarryForwardAmountCalculator` should calculate carried-forward amount from
  already-net pool money.
- `PoolOutcomeResolver` should decide `PAYABLE`, `VOID_REFUND`, or
  `CARRY_FORWARD`.
- `CarryForwardTargetResolver` should resolve meeting / zone target separately
  from dividend arithmetic.
- `DividendCalculator` should calculate payout from `availableDividendPool`; it
  should not perform carry-forward target lookup.

### Carry-Forward Target Resolution

Target resolution starts after dividend declaration. The declaration supplies
`poolOutcome = CARRY_FORWARD`, an empty payable dividend map, and
`carriedForwardAmount = availableDividendPool`. It does not decide the next race.

Tote scheme Clause 3.14 resolution order:

1. same bet type / pool type
2. next scheduled race in the same meeting after the source race
3. next scheduled race in the same zone if the source meeting has no later race
4. external announcement / determination when the meeting or zone is outside the
   scheme table

Proposed service boundary:

```text
CarryForwardTargetResolver
  input:
    sourceRaceId
    sourceRaceNumber / sequence
    sourceRaceStartTime
    sourceMeetingId / sourceMeetingName
    sourceZone
    betPoolType
    future race schedule
    meeting-to-zone mapping
  output:
    targetRaceId, if resolved
    targetMeetingId / targetMeetingName
    targetZone
    targetBetPoolType
    resolutionStatus
```

Resolution statuses:

- `RESOLVED_NEXT_RACE_SAME_MEETING`
- `RESOLVED_NEXT_RACE_SAME_ZONE`
- `PENDING_EXTERNAL_ANNOUNCEMENT`
- `NO_TARGET_FOUND`

Required schedule port capability:

- find the next scheduled race in the same meeting after the source race
- find the next scheduled race in the same zone after the source race
- exclude cancelled, void, unavailable, or closed races where jackpot allocation
  is no longer possible
- filter by whether the same bet type is offered in the target race when pool
  availability data exists

Existing Zero schedule data:

- Event Service `RaceEntity` stores `raceId`, `meetingId`, `raceNumber`,
  `scheduledStartTime`, `meetingName`, `venue`, `status`, and race pool rows.
- Event Info `RaceViewEntity` exposes similar read-side race fields plus pool
  codes through `RacePoolViewEntity`.
- Common race events carry race and meeting identifiers plus scheduled start,
  but they do not currently carry scheme zone.

Settlement-owned projection:

- `settlement_carry_forward_race_schedule` is the schedule projection used by
  carry-forward target resolution.
- It is populated from Event / Event-Info integration events. Settlement must
  not read Event Service or Event Info Service database tables directly.
- `RaceCreatedData` creates or updates race facts.
- `RaceOpenedData`, `RaceClosedData`, and `RaceCancelledData` update race
  lifecycle status.
- `PoolActivatedData` adds active jackpot pool eligibility for `TCE`, `TRO`, and
  `QTT`.
- `PoolCancelledData` removes eligibility by marking the pool unavailable.
- Projection identity is `raceId`; repeated events must be idempotent.
- Race facts and pool facts use separate timestamps:
  `raceFactsUpdatedAt` and `poolFactsUpdatedAt`.
- Stale race updates are ignored only against `raceFactsUpdatedAt`; stale pool
  updates are ignored only against `poolFactsUpdatedAt`.
- Pool events before race events are retained in
  `settlement_carry_forward_pending_pool_event` by deterministic key
  `raceId + poolType`.
- Race creation completes the schedule projection and applies pending pool facts;
  applied pending rows are removed.
- Pending pool events do not create guessed race rows, and incomplete data is not
  returned as resolver candidates.

Race events do not carry scheme zone. Use effective-dated `MeetingZoneMapping`
with actual Event meeting codes/names. Do not derive zone from venue heuristics.
If mapping is missing, skip the projection update and treat mapping data as an
approved-reference-data gap.

Future reconciliation should use an explicit `RaceScheduleSnapshotSource` backed
by Event Info API / contract data. It must not query Event/Event-Info persistence
tables directly.

`MeetingZoneMapping` should be a separate rule/configuration source based on
tote scheme Clause 3.4. Unknown mapping should return
`PENDING_EXTERNAL_ANNOUNCEMENT`, not a guessed target.

Recommended persistence fields, when implementation starts:

- `carryForwardTargetRaceId`
- `carryForwardTargetMeetingId`
- `carryForwardTargetZone`
- `carryForwardTargetPoolType`
- `carryForwardResolutionStatus`
- `carryForwardResolutionReason`
- `carryForwardResolvedAt`

Keep this out of `DividendCalculator` and `LocalCalculatedDividendPolicy`.
Target resolution belongs in an application/domain service after declaration.

Product-specific appendix rules determine whether a product uses fallback,
redistribution, void/refund, or jackpot/carry-forward. Do not generalise one
product's unbacked behavior to all products.

For jackpot-supported products such as `TCE`, `TRO`, `QDO`, `QTT`, and `TTR`,
unbacked winning combinations trigger carry-forward / jackpot behavior according
to the tote scheme. The pool is carried forward to the same bet type in the next
scheduled race in the same meeting, or the next scheduled race in the same zone
if the meeting has ended. The current LOCAL_CALCULATED implementation phase
completes QTT coverage only; `QDO`, `DOUBLE_TRIO` / `DTR`, and `TTR` remain
deferred and should be unsupported / pending until explicitly implemented.

`DOUBLE_TRIO` is also present in Zero's rule set and has jackpot behavior when
all winning combinations are unbacked. It should be modelled separately when
multi-leg jackpot support is in scope.

### PLACE / PLA Group Rule

`PLACE` / `PLA` resolves dead-heat backed/unbacked allocation by payable placing
group:

1. Derive all theoretical place-winning selections.
2. Group them by occupied placing group.
3. A group is payable if at least one selection in that group is backed.
4. Fully unbacked groups are excluded from payout allocation.
5. Re-normalise final allocation across payable groups.
6. Split each payable group's allocation across backed selections inside that
   group.
7. Display every theoretical place winner, including unbacked selections.

For `[3-5]-[6-9-10]`:

- Group A `[3,5]` covers 1st/2nd.
- Group B `[6,9,10]` covers 3rd.
- Theoretical allocations are `3=1/3`, `5=1/3`, `6=1/9`, `9=1/9`, `10=1/9`.

If `3`, `6`, and `9` are backed while `5` and `10` are unbacked:

- Group A and Group B are both payable, so each group gets `1/2`.
- `3` receives Group A's full `1/2`.
- `6` and `9` split Group B's `1/2`, receiving `1/4` each.
- `5` and `10` display as `UNBACKED`.

If `6`, `9`, and `10` are all unbacked while `3` and `5` are backed:

- Group B is excluded.
- Group A receives final allocation `1`.
- `3` and `5` split Group A, receiving `1/2` each.
- `6`, `9`, and `10` display as `UNBACKED`.

Examples:

- WIN dead heat: if Horse 1 and Horse 2 each have theoretical allocation `1/2`,
  but Horse 2 is unbacked and Horse 1 is backed, Horse 1's final payout
  allocation is `1` where the product rule says backed winners share the pool.
  Horse 2 remains visible as `UNBACKED` with zero dividend and zero payable.
- PFT: if nine theoretical combinations each have allocation `2/27`, but only
  three are backed, display all nine combinations. The six unbacked combinations
  show `UNBACKED` with zero final allocation, zero dividend, and zero payable.
  Total applicable allocation is `18/27` and final allocation per backed
  combination is `2/9`.

Design guidance:

- `WinningSelectionResolver` derives all theoretical winning selections.
- `BackedSelectionResolver` or `UnbackedResolutionPolicy` determines backed and
  unbacked status.
- `AllocationNormalizer` calculates final payout allocation for backed
  selections.
- `DividendCalculator` calculates dividends only for payable backed selections.
- Result reporting combines payable and unbacked winning selections for display.

## Business Reference Extraction

Historical business validation material used race scenarios and pool areas for
`WIN`, `SHW`/Place, `QU`/Forecast, `OMN`/Place Forecast, and `TRI`/Tierce. The
useful MVP concepts have been extracted into domain rules and explicit JSON
fixtures:

- winning selection derivation
- winning units
- net pool allocation
- raw and declared dividends
- dividend payable
- fraction / surplus
- local minimum-dividend subsidy/top-up
- pool and settlement totals

Do not parse spreadsheet files in production and do not make production code
depend on Excel or Apache POI. Any future business reference data should be
converted into committed test fixtures under `src/test`.

## Out Of MVP Scope

- commingling
- STC / host declared dividends
- imported official dividend
- commingling fee
- host subsidy / host top-up
- external totalisator settlement
- cross-pool jackpot carry-forward unless explicitly implemented
- bracketed starters unless explicitly implemented
- dead-heat variants beyond the documented `LOCAL_CALCULATED` rules unless explicitly implemented

## Fixture Coverage

Local-only fixtures live under `src/test/resources/dividend/local/` and encode
the extracted business reference values as explicit inputs and expected outputs.
Current fixture groups cover:

- `local-win-simple.json`
- `local-place-simple.json`
- `local-forecast-simple.json`
- `local-place-forecast-simple.json`
- `local-tierce-simple.json`
- `local-fraction-rounding.json`
- unbacked WIN / PLACE / PLACE FORECAST fallback, redistribution, and
  void/refund scenarios under `unbacked/`
- backed and unbacked dead-heat allocation scenarios under `dead-heat/`

Next FORECAST fixtures may be active because `FCT` uses fallback / void-refund
behavior:

- `local-forecast-unbacked-normal-fallback-1st-3rd.json`
- `local-forecast-unbacked-normal-fallback-2nd-3rd.json`
- `local-forecast-all-fallback-unbacked-void-refund.json`
- `local-forecast-deadheat-first-two-backed.json`
- `local-forecast-deadheat-second-two-backed.json`

Next TIERCE fixtures should be split:

- active backed fixtures: `local-tierce-simple-backed.json`,
  `local-tierce-deadheat-first-two-backed.json`,
  `local-tierce-deadheat-third-two-backed.json`
- pending jackpot fixtures under `local/jackpot/`:
  `local-tierce-unbacked-winning-combo-carry-forward-pending.json`
  `local-trio-unbacked-winning-combo-carry-forward-pending.json`
  `local-quartet-unbacked-winning-combo-carry-forward-pending.json`
  `local-quadro-unbacked-winning-combo-carry-forward-pending.json`
  `local-triple-trio-unbacked-winning-combo-carry-forward-pending.json`

Pending jackpot fixtures should document that no payable dividend is produced,
the pool is not void/refunded, and the target pool outcome is `CARRY_FORWARD` /
jackpot. They should remain disabled or pending until jackpot/carry-forward
implementation is in scope.

Each fixture includes bet data, race result, expected winning selections,
winning units, allocation weights, raw dividend, declared dividend, dividend
payable, fraction, subsidy/top-up, result status, and settlement totals. Future
local minimum-dividend fixtures should be added here when that policy is
configured for a concrete product rule.
