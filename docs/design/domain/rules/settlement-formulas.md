# Settlement Formulas

This document defines the **canonical settlement formulas** for the Zero Project betting system.
It ensures deterministic, auditable, and reproducible payout calculations across all bet types.

---

## 1. Current Scope: LOCAL_CALCULATED

Zero MVP supports `LOCAL_CALCULATED` dividends only.

`LOCAL_CALCULATED` means Settlement derives dividends from local accepted bet
records, local race results, local pool deductions, and the active rounding
policy. Production code must not parse spreadsheet files or depend on
spreadsheet formulas.

Out of current MVP scope:

- commingling
- STC or host-declared dividends
- imported official dividends
- commingling fee
- host subsidy or host top-up
- external totalisator settlement
- cross-pool jackpot carry-forward unless explicitly implemented elsewhere
- bracketed starters unless explicitly implemented elsewhere
- dead-heat variants beyond the documented `LOCAL_CALCULATED` rules unless
  explicitly implemented elsewhere

If business reference material contains commingling-like behavior, treat those
rows as future validation material, not as the current MVP oracle.

## Rule source hierarchy

Use this precedence when product rules, worked examples, fixtures, and
implementation appear to disagree:

1. Tote scheme / official game rules
   - Canonical source of truth for product rules.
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

---

## 2. Local Dividend Inputs

The local dividend engine starts from domain facts already owned by Zero:

- accepted bet records for the pool
- bet type / pool type
- race result
- stake, unit, and selection for each accepted bet
- refunded or voided bets, if any
- commission / tax / takeout rate
- dividend rounding policy
- optional local minimum-dividend policy

All money, units, fractions, dividends, and settlement amounts must be handled
as decimal values. Do not use binary floating point for these calculations.

---

## 3. Local Formula Chain

For each pool:

- `grossInvestment = sum of accepted stake for the pool`
- `refundAmount = sum of refunded / voided stake`
- `netInvestment = grossInvestment - refundAmount`
- `takeoutAmount = netInvestment * takeoutRate`
- `netPool = netInvestment - takeoutAmount`

For each winning selection or winning allocation:

- `winningUnits = sum of units on the winning selection`
- `allocatedNetPool = netPool * finalPayoutAllocationWeight`
- `rawDividend = allocatedNetPool / winningUnits`
- `declaredDividend = rawDividend after dividend rounding / truncation policy`
- `dividendPayable = declaredDividend * winningUnits`
- `fraction = allocatedNetPool - dividendPayable`, when `allocatedNetPool >= dividendPayable`
- `subsidyOrTopUp = dividendPayable - allocatedNetPool`, only when payable exceeds allocation because of a local minimum-dividend rule

In normal `LOCAL_CALCULATED` cases, `subsidyOrTopUp` is `0.00`. It appears only
when an enabled local minimum-dividend policy floors the declared dividend above
what the available local allocation can fund.

All dividends are expressed per base unit stake.

### 3.1 Fraction / Surplus

`Fraction`, `surplus`, or `breakage` is the residual amount left in the already
net pool allocation after the declared dividend is rounded and multiplied back
across all winning units.

- **Commission** and other deductions are removed first to produce the **net pool**.
- **Fraction / surplus** is calculated afterwards from the payout declaration step.

Allocation-level formula:

- `fraction = allocatedNetPool - dividendPayable`

Where:
- `dividendPayable = declaredDividend * winningUnits`
- `fraction` is not commission; it is a separate residual created by declared dividend precision

If a local minimum dividend pushes `dividendPayable` above `allocatedNetPool`,
record the excess as `subsidyOrTopUp` instead of treating it as ordinary
fraction.

Example:
- Allocated Net Pool = `820.00`
- Winning Units = `19`
- Raw Dividend = `820 / 19 = 43.1578947368...`
- Declared dividend = `43` per unit after rounding down to the nearest whole dollar
- Dividend Payable = `43 * 19 = 817`
- Fraction = `820 - 817 = 3`

The important rule is that fraction is evaluated at the pool-allocation level.
It should not be described as "rounding the fractional tail of one unit" in
isolation.

---

## 4. Winning Selection Rules For MVP Pools

Some business labels differ from the domain model. Current aliases:

| Business label | Domain pool type | Meaning |
|---|---|---|
| `WIN` | `WIN` | Win |
| `SHW` or `PLA` | `PLACE` | Place |
| `QU` or `FCT` | `FORECAST` | Forecast |
| `OMN` or `PFT` | `PLACE_FORECAST` | Place Forecast |
| `TRI` or `TCE` | `TIERCE` | Tierce |
| `TRO` | `TRIO` | Trio |
| `QTT` | `QUARTET` | Quartet |
| `QDO` | `QUADRO` | Quadro |
| `TTR` | `TRIPLE_TRIO` | Triple Trio |

Current MVP winning-selection derivation:

- `WIN`: runner at position 1 wins.
- `PLACE`: place-winning runners are derived from the race result slots in scope for the product, normally the first three placing positions for current MVP vectors.
- `FORECAST`: winning selection is the unordered pair formed by the first two finishers.
- `PLACE_FORECAST`: winning selections are the unordered place-forecast pairs among the place-winning runners.
- `TIERCE`: winning selection is the exact ordered sequence of the first three finishers.

Only backed winning selections have winning units. If a winning selection is not
backed, its units are zero and the pool is handled by the product-specific
unbacked rule.

Current local unbacked rule split:

- Fallback / redistribution / void-refund products:
  - `WIN`
  - `PLACE` / `SHW` / `PLA`
  - `FORECAST` / `QU` / `FCT`
  - `PLACE_FORECAST` / `OMN` / `PFT`
- Jackpot / carry-forward target products:
  - `TIERCE` / `TCE` / `TRI`
  - `TRIO` / `TRO`
  - `QUARTET` / `QTT`
  - `QUADRO` / `QDO`
  - `DOUBLE_TRIO`
  - `TRIPLE_TRIO` / `TTR`

For `TIERCE`, `TRIO`, `QUARTET`, `QUADRO`, `DOUBLE_TRIO`, and `TRIPLE_TRIO`, an
unbacked winning combination must not be modelled as local void/refund. The
target business behavior is `CARRY_FORWARD` / jackpot. Implementation and
active fixtures may remain pending until jackpot handling is explicitly in scope.

Current Zero LOCAL_CALCULATED implementation phase:

- active jackpot coverage: `TIERCE` / `TCE`, `TRIO` / `TRO`, and
  `QUARTET` / `QTT`
- deferred jackpot products: `QUADRO` / `QDO`, `DOUBLE_TRIO` / `DTR`, and
  `TRIPLE_TRIO` / `TTR`

Deferred jackpot products remain governed by the tote scheme, but must not be
silently settled as fallback / redistribution / void-refund products. If they
are encountered before implementation, treat them as unsupported or pending
rather than incorrectly settled.

---

## 5. Allocation Behavior

The net pool is allocated before raw dividend calculation. The dividend
calculator must consume final payout allocations, not raw dead-heat allocations.

Key terms:

- `theoreticalWinningSelection`: a selection derived from the race result and
  product rule. It remains a winning selection even when no accepted bet backed
  it.
- `backedWinningSelection`: a theoretical winning selection with winning units
  greater than zero. It participates in final payout allocation and dividend
  calculation.
- `unbackedWinningSelection`: a theoretical winning selection with zero winning
  units. It remains visible in result reporting, but its final payout allocation,
  declared dividend, and dividend payable are zero.
- `theoreticalAllocationWeight`: the initial allocation weight produced from the
  race result and product rule, including dead-heat rules.
- `finalPayoutAllocationWeight`: the allocation weight after backed/unbacked
  resolution and any product-specific re-normalisation.

Backed/unbacked status is evaluated at selection level:

- For `WIN` and `PLACE`, the selection is usually a horse / starter number.
- For `FORECAST`, `PLACE_FORECAST`, `TIERCE`, `TRIO`, `QUARTET`, and `QUADRO`,
  the selection is a combination.

General allocation process:

1. Resolve theoretical winning selections from the race result.
2. Resolve theoretical allocation weights from the product rule, including
   dead-heat rules.
3. Determine backed status for each winning selection or winning combination.
4. Remove or resolve unbacked selections according to the product-specific
   unbacked rule for payout purposes.
5. Re-normalise the applicable allocation among the remaining backed winning
   selections where the product rule says backed winners share the pool.
6. Calculate dividends using `finalPayoutAllocationWeight`.

Do not remove unbacked winning selections from result output. Result reporting
must combine payable backed winners and unbacked theoretical winners:

| Selection | Theoretical allocation | Backed units | Final payout allocation | Declared dividend | Payable | Status |
|---|---:|---:|---:|---:|---:|---|
| Horse 1 | `1/2` | `10` | `1` | calculated | calculated | `PAYABLE` |
| Horse 2 | `1/2` | `0` | `0` | `0` | `0` | `UNBACKED` |

An `unbackedWinningSelection` must be displayed with:

- `status = UNBACKED`
- `winningUnits = 0`
- `finalPayoutAllocationWeight = 0`
- `declaredDividend = 0`
- `dividendPayable = 0`

Pool defaults for backed winners:

- `WIN`: full net pool allocated to the winning horse selection.
- `PLACE`: net pool split across place-winning selections according to the active place allocation rule; current simple MVP vectors use equal allocation by place slot.
- `FORECAST`: net pool allocated to backed winning forecast selection(s).
- `PLACE_FORECAST`: net pool allocated across backed winning place-forecast combinations.
- `TIERCE`: net pool allocated to backed exact-order winning tierce selection(s).

Unbacked redistribution is product-specific and must be documented here before
implementation.

Example, WIN dead heat:

- Horse 1 and Horse 2 dead heat for 1st.
- Both Horse 1 and Horse 2 are `theoreticalWinningSelection` values.
- The theoretical allocation is Horse 1 = `1/2`, Horse 2 = `1/2`.
- Horse 2 is unbacked and Horse 1 is backed.
- Horse 2 remains visible in the result as `UNBACKED`.
- Horse 2 has `declaredDividend = 0`, `dividendPayable = 0`, and
  `finalPayoutAllocationWeight = 0`.
- If the product rule says backed winners share the applicable pool, Horse 1
  receives the redistributed `finalPayoutAllocationWeight = 1`.
- Dividend uses Horse 1's final allocation of `1`, not the original `1/2`.

Example, Place Forecast:

- Nine theoretical winning combinations each have allocation `2/27`.
- Only three of those combinations are backed.
- Display all nine theoretical winning combinations.
- The six unbacked combinations appear with `status = UNBACKED`,
  `winningUnits = 0`, `finalPayoutAllocationWeight = 0`,
  `declaredDividend = 0`, and `dividendPayable = 0`.
- Total applicable allocation is `9 * 2/27 = 18/27`.
- Final allocation per backed combination is `(18/27) / 3 = 2/9`.

Suggested design responsibilities:

- `WinningSelectionResolver` derives all theoretical winning selections.
- `BackedSelectionResolver` or `UnbackedResolutionPolicy` determines backed and
  unbacked status.
- `AllocationNormalizer` calculates final payout allocation for backed
  selections.
- `DividendCalculator` calculates dividends only for payable backed selections.
- Result reporting combines payable and unbacked winning selections for display.

### 5.1 PLACE / PLA Payable Placing Groups

`PLACE` / `PLA` uses payable placing groups when resolving backed/unbacked
dead-heat outcomes.

Rules:

1. Derive all theoretical place-winning selections from the race result.
2. Group selections by occupied placing group.
3. A placing group is payable if at least one selection in that group is backed.
4. Fully unbacked placing groups are excluded from payout allocation.
5. Re-normalise final payout allocation across payable placing groups.
6. Within each payable placing group, split that group's final allocation across
   backed selections only.
7. Keep every theoretical place-winning selection in result output. Unbacked
   selections display `UNBACKED` with zero final allocation, zero declared
   dividend, and zero payable.

Example result `[3-5]-[6-9-10]`:

- Group A: `[3,5]`, dead heat for 1st/2nd.
- Group B: `[6,9,10]`, dead heat for 3rd.
- Theoretical selections remain `PLACE:3`, `PLACE:5`, `PLACE:6`, `PLACE:9`,
  and `PLACE:10`.
- Theoretical allocations are `1/3`, `1/3`, `1/9`, `1/9`, `1/9`.

If `3`, `6`, and `9` are backed while `5` and `10` are unbacked:

| Selection | Theoretical allocation | Final payout allocation | Status |
|---|---:|---:|---|
| `PLACE:3` | `1/3` | `1/2` | `PAYABLE` |
| `PLACE:5` | `1/3` | `0` | `UNBACKED` |
| `PLACE:6` | `1/9` | `1/4` | `PAYABLE` |
| `PLACE:9` | `1/9` | `1/4` | `PAYABLE` |
| `PLACE:10` | `1/9` | `0` | `UNBACKED` |

Reason:

- Group A is payable because `3` is backed.
- Group B is payable because `6` and `9` are backed.
- Two payable groups remain, so each group receives `1/2`.
- Group A's `1/2` goes fully to backed selection `3`.
- Group B's `1/2` is split by backed selections `6` and `9`, so each receives
  `1/4`.

If `6`, `9`, and `10` are all unbacked while `3` and `5` are backed:

| Selection | Theoretical allocation | Final payout allocation | Status |
|---|---:|---:|---|
| `PLACE:3` | `1/3` | `1/2` | `PAYABLE` |
| `PLACE:5` | `1/3` | `1/2` | `PAYABLE` |
| `PLACE:6` | `1/9` | `0` | `UNBACKED` |
| `PLACE:9` | `1/9` | `0` | `UNBACKED` |
| `PLACE:10` | `1/9` | `0` | `UNBACKED` |

Reason:

- Group B is fully unbacked, so it is excluded from payout allocation.
- Group A is the only payable group, so Group A receives `1`.
- Group A's `1` is split between backed selections `3` and `5`.

---

## 6. Rounding Rules

- Internal calculation precision must remain high-precision decimal until the declared rounding point.
- Current active dividend policy is whole-dollar down.
- Bet payout amounts are derived from declared dividends and winning units.
- Refunds remain exact unless a product-specific rule states otherwise.
- Minimum dividend policy is local-only in current MVP. It may floor a positive declared dividend for configured pool types, creating `subsidyOrTopUp` if payable exceeds the local allocation.

---

## 7. Settlement Totals

Settlement uses declared dividends, not raw dividends.

For each winning settled bet:

- `betPayout = declaredDividend * betUnits`

For the pool:

- `settlementTotal = sum of betPayout for winning settled bets`

Refund settlement is separate from dividend payable. Refunded or voided stake is
included in `refundAmount` before net-pool calculation and should not also be
treated as winning units.

---

## 8. Business-Reference Validation Approach

Business validation material has been distilled into domain rules and committed
test fixtures. The useful `LOCAL_CALCULATED` concepts are:

- race scenarios with pool areas for `WIN`, `SHW`/Place, `QU`/Forecast,
  `OMN`/Place Forecast, and `TRI`/Tierce
- winning selection derivation
- winning units
- declared dividend
- dividend payable
- fraction / surplus
- subsidy/top-up when a local minimum-dividend policy applies
- pool settlement, race settlement, and meeting summary totals

Validation rules:

- Do not parse spreadsheet files in production code.
- Do not copy spreadsheet formulas into production wording or code.
- Translate business examples into domain rules first.
- Convert reference values into explicit committed test fixtures.
- Fixture loading belongs under `src/test` only.
- Production dividend logic must remain independent of Excel, Apache POI, and
  spreadsheet formula execution.

Rows or examples that imply commingling, STC/host-derived dividends, host
subsidy/top-up, imported declared dividends, or external totalisator settlement
remain future / out of MVP scope.

---

## 9. LOCAL_CALCULATED Dead-Heat Validation Scenarios

Dead heat does not reduce the original bet stake in the current local dividend
formula. Dead heat produces theoretical allocation weights. Dividend arithmetic
then uses `finalPayoutAllocationWeight` after backed/unbacked resolution.

### 9.1 WIN Dead Heat

- Two horses dead heat for 1st: each theoretical allocation is `1/2`.
- If both are backed, each final payout allocation remains `1/2`.
- If one is unbacked and one is backed, the backed winner receives final payout
  allocation `1`, and the unbacked winner remains visible with zero dividend and
  zero payable.

### 9.2 PLACE Dead Heat

- A two-horse dead heat for 1st consumes the 1st and 2nd place slots.
- In a 3-place race with a normal 3rd placed horse, allocations are `1/3`,
  `1/3`, and `1/3`.
- If three horses dead heat for 3rd, the remaining 3rd-place allocation is split
  across them, so each receives `1/9`.

### 9.3 PLACE FORECAST Dead Heat

- With two horses dead heating for 1st and one horse placed 3rd, combinations
  `1-2`, `1-3`, and `2-3` each receive allocation `1/3`.
- With two horses dead heating for 1st and three horses dead heating for 3rd:
  - the `1st+1st` combination receives allocation `1/3`
  - each `1st+3rd` combination receives allocation `2/27`
  - each `3rd+3rd` combination receives allocation `2/27`
- If only some combinations in an allocation group are backed, backed
  combinations share that group's total applicable allocation.

---

## 10. Refund Rules

- **Scratched Horse**:
  Stake fully refunded.

- **Non-Runners in Exotic Bets**:
    - Stake recalculated based on reduced combinations.
    - If a bet becomes invalid (e.g., all selections scratched), full refund.

- **Insufficient Starters**:
    - Win requires at least 2 starters.
    - Place requires at least 4 starters.
    - Pools voided if conditions not met → stakes refunded.

---

## 11. Jackpot Carry-Forwards

Cross-pool jackpot carry-forward is not part of the local dividend formula unless
the relevant product rule is explicitly implemented and tested.

Tote scheme Clause 3.14 states that where one or more winning combinations /
selections are unbacked and the relevant product rule calls for jackpot, the net
betting pool plus any declared added money that forms part of that net betting
pool is carried forward as jackpot.

Carry-forward target:

- same bet type
- next scheduled race in the same meeting
- if no races remain in that meeting, the next scheduled race in the same zone
- if the race belongs to a meeting outside the scheme table, the carry-forward
  target is externally announced / determined by Singapore Pools

Amount carried forward:

- use the net betting pool for the product / pool
- include declared added money / jackpot addition only where it forms part of the
  net betting pool under the scheme
- subtract any amount already payable if the product rule allows partial payout
  to backed winning combinations
- do not carry forward gross investment
- do not include refunded stake
- do not treat jackpot as dividend payable
- do not treat jackpot as void/refund

### 11.1 Jackpot Commission Treatment

Commission / takeout applies to new betting turnover only. The tote scheme
describes jackpot carry-forward as carrying the net betting pool forward. Zero
therefore treats outgoing jackpot as already net of source-race commission and
does not deduct commission from that same money again when it arrives in a later
race.

Race N current product pool:

```text
commissionBase =
    grossInvestment
  - refundAmount

commission =
    commissionBase * commissionRate

currentRaceNetPool =
    commissionBase
  - commission
```

If a jackpot-supported product has no backed payable winning combination:

```text
carriedForwardAmount =
    currentRaceNetPool
  + declaredAddedMoney
  + incomingCarryForwardAmount

poolOutcome = CARRY_FORWARD
dividends() = empty payable map
resultRows = theoretical winning selections with zero dividend and UNBACKED /
             CARRY_FORWARD status
```

For partial-payout products, subtract any amount already payable only when the
product-specific rule carries forward the remaining eligible pool.

Race N+1 current product pool:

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

Incoming carry-forward is already net pool money from the source race.
Declared added money is added to the distributable / carry-forward pool
according to product rules and is not customer betting turnover.

Terminology:

- `currentRaceNetPool`: the net pool created from the current race's new betting
  turnover after refund and commission
- `incomingCarryForwardAmount`: jackpot money already netted in a previous race
- `availableDividendPool`: the amount available either for payout or for further
  carry-forward
- `carriedForwardAmount`: the amount leaving this race as jackpot when no backed
  payable winning combination exists

Example:

Race 1:

```text
grossInvestment = 10000
refundAmount = 0
commissionRate = 25%
commissionBase = 10000
commission = 2500
currentRaceNetPool = 7500
```

If the winning `TCE` combination is unbacked:

```text
carriedForwardAmount = 7500
poolOutcome = CARRY_FORWARD
```

Race 2:

```text
grossInvestment = 8000
refundAmount = 0
commissionRate = 25%
commissionBase = 8000
commission = 2000
currentRaceNetPool = 6000
incomingCarryForwardAmount = 7500
availableDividendPool = 13500
```

If the winning `TCE` combination has `15` winning units:

```text
rawDividend = 13500 / 15 = 900
```

Do not deduct another 25% from the `7500` incoming jackpot.

If a legacy finance / accounting policy explicitly treats incoming jackpot as
commissionable again, that is a business override and must be documented
separately. The default Zero interpretation follows the tote-scheme wording that
the net betting pool is carried forward, so no second commission is applied to
incoming jackpot.

Design recommendation:

- `PoolMoney` / `PoolFinancials`
  - `grossInvestment`
  - `refundAmount`
  - `commissionBase`
  - `commission`
  - `currentRaceNetPool`
  - `incomingCarryForwardAmount`
  - `declaredAddedMoney`
  - `availableDividendPool`
- `CarryForwardAmountCalculator`
  - calculates `carriedForwardAmount` from already-net pool money
- `PoolOutcomeResolver`
  - decides `PAYABLE`, `VOID_REFUND`, or `CARRY_FORWARD`
- `CarryForwardTargetResolver`
  - resolves the future race / pool target separately from dividend arithmetic

Do not hide jackpot / takeout behavior inside generic dividend arithmetic.
`DividendCalculator` / `LocalCalculatedDividendPolicy` should calculate payout
from `availableDividendPool`; meeting / zone target lookup belongs outside
dividend arithmetic.

### 11.2 Carry-Forward Target Resolution

Carry-forward target resolution is separate from dividend arithmetic. Dividend
calculation ends when it has declared:

```text
poolOutcome = CARRY_FORWARD
carriedForwardAmount = availableDividendPool
dividends() = empty payable map
```

A later application/domain service should resolve where that amount goes. The
resolver must follow tote scheme Clause 3.14:

1. target the same bet type / pool type
2. prefer the next scheduled race in the same meeting after the source race
3. if no later race exists in that meeting, use the next scheduled race in the
   same zone
4. if the source meeting / zone is outside the scheme table, leave the target
   pending for external announcement / determination

Existing schedule data in Zero:

- Event Service `RaceEntity` owns `raceId`, `meetingId`, `raceNumber`,
  `scheduledStartTime`, `meetingName`, `venue`, `status`, and `RacePoolEntity`
  pool availability (`poolCode`, `status`).
- Event Info `RaceViewEntity` exposes a read model with `raceId`, `meetingId`,
  `raceNumber`, `scheduledStartTime`, `meetingName`, `venue`, `phase`, and
  `RacePoolViewEntity.poolCode`.
- Common race events (`RaceCreatedData`, `RaceOpenedData`) carry `raceId`,
  `meetingId`, `raceNumber`, `scheduledStart`, and opened pool identifiers, but
  do not currently carry scheme zone.

Settlement keeps its own carry-forward schedule projection in
`settlement_carry_forward_race_schedule`. This projection is populated from
Event / Event-Info integration events and is the only schedule table used by
carry-forward target resolution. Settlement must not query Event Service or
Event Info Service persistence tables directly.

Projection maintenance rules:

- `RaceCreatedData` inserts or updates race facts: `raceId`, `meetingId`,
  meeting code / name, race number, scheduled start time, and scheduled status.
- `RaceOpenedData`, `RaceClosedData`, and `RaceCancelledData` update lifecycle
  status.
- `PoolActivatedData` marks active jackpot pool types (`TCE`, `TRO`, `QTT`) as
  offered for carry-forward target eligibility.
- `PoolCancelledData` marks the pool type unavailable for carry-forward target
  eligibility.
- Repeated delivery is idempotent because the projection identity is `raceId`.
- Race facts and pool facts use separate source timestamps:
  `raceFactsUpdatedAt` and `poolFactsUpdatedAt`. A newer pool event must not
  block an older-but-necessary race creation event from completing meeting,
  schedule, and zone data.
- Stale race updates are rejected only against `raceFactsUpdatedAt`; stale pool
  updates are rejected only against `poolFactsUpdatedAt`.
- Pool events that arrive before the corresponding race projection are stored in
  `settlement_carry_forward_pending_pool_event` by deterministic key
  `raceId + poolType`.
- `RaceCreatedData` creates or completes the race projection and atomically
  applies any pending pool facts. Applied pending records are removed.
- Pending pool events must not create guessed race rows. Incomplete race rows are
  not returned by `RaceScheduleRepository`.

Current active jackpot pool aliases for projection eligibility:

- `TIERCE` / `TCE`
- `TRIO` / `TRO` / `TRI`
- `QUARTET` / `QTT`

Deferred jackpot products (`QDO`, `DTR`, `TTR`) may be recognised by adapters but
must not be activated for settlement target resolution until their product
implementation is explicitly added.

Race events do not currently carry scheme zone. The projection must resolve zone
from the effective-dated `MeetingZoneMapping` using actual Event meeting
codes/names. If mapping data is absent, the projection update is skipped and the
mapping-data gap must be fixed through approved reference data. Do not derive
zone from venue heuristics.

Future reconciliation / backfill:

```java
interface RaceScheduleSnapshotSource {
    List<RaceScheduleSnapshot> findUpcomingRaces(Instant from, Instant to);
}
```

The event stream should maintain the projection continuously. A future snapshot
source should backfill or repair missed events by reading an explicit Event Info
API / contract, not by querying Event/Event-Info database tables.

Proposed application/domain service:

```java
interface CarryForwardTargetResolver {
    CarryForwardTargetResolution resolve(CarryForwardTargetRequest request);
}
```

`CarryForwardTargetRequest` should contain:

- `sourceRaceId`
- `sourceRaceNumber` or sequence
- `sourceRaceStartTime`
- `sourceMeetingId`
- `sourceMeetingName`
- `sourceZone`
- `betPoolType`
- available future races / schedule view
- meeting-to-zone mapping version

`CarryForwardTargetResolution` should contain:

- `targetRaceId`, when resolved
- `targetMeetingId`
- `targetMeetingName`
- `targetZone`
- `targetBetPoolType`
- `resolutionStatus`
- optional `reason` for pending / unresolved outcomes

Recommended statuses:

- `RESOLVED_NEXT_RACE_SAME_MEETING`
- `RESOLVED_NEXT_RACE_SAME_ZONE`
- `PENDING_EXTERNAL_ANNOUNCEMENT`
- `NO_TARGET_FOUND`

Recommended port:

```java
interface RaceScheduleRepository {
    Optional<ScheduledRace> findNextRaceInMeeting(
            String meetingId,
            int sourceRaceNumber,
            Instant sourceRaceStartTime,
            String betPoolType);

    Optional<ScheduledRace> findNextRaceInZone(
            String zone,
            Instant sourceRaceStartTime,
            String betPoolType);
}
```

The port should exclude cancelled, void, unavailable, or closed schedule rows
where the target pool can no longer accept jackpot allocation. If target pool
availability is modelled, the query must require the same bet type to be offered
in the target race. If availability is not yet modelled, the resolver should
return a pending / no-target status rather than guessing.

`MeetingZoneMapping` should be a separate rule/configuration source based on
tote scheme Clause 3.4. It should answer whether a meeting belongs to a listed
scheme zone. Unknown or unsupported meeting / zone values should produce
`PENDING_EXTERNAL_ANNOUNCEMENT`, not an invented same-zone target.

Target persistence should be added only when implementation starts. Likely
fields on the declared dividend / carry-forward record are:

- `carryForwardTargetRaceId`
- `carryForwardTargetMeetingId`
- `carryForwardTargetZone`
- `carryForwardTargetPoolType`
- `carryForwardResolutionStatus`
- `carryForwardResolutionReason`
- `carryForwardResolvedAt`

Do not put target lookup inside `DividendCalculator` or
`LocalCalculatedDividendPolicy`.
`LocalCalculatedDividendPolicy`. The declaration model can expose the amount and
pool outcome; a use-case service should coordinate target resolution and
persistence after declaration.

For `TIERCE` / `TCE` / `TRI`, `TRIO` / `TRO`, `QUARTET` / `QTT`,
`QUADRO` / `QDO`, `DOUBLE_TRIO` / `DTR`, and `TRIPLE_TRIO` / `TTR`, unbacked winning
combinations trigger jackpot / carry-forward target behavior. Do not model
all-unbacked outcomes for these products as local void/refund.

Zero's current LOCAL_CALCULATED implementation phase completes QTT coverage
only. `QUADRO` / `QDO`, `DOUBLE_TRIO` / `DTR`, and `TRIPLE_TRIO` / `TTR` are
intentionally deferred; until implemented they should remain unsupported /
pending, not settled with a WIN / PLACE / FCT / PFT-style void-refund outcome.

Product-specific appendix rules determine whether a product uses fallback,
redistribution, void/refund, or jackpot/carry-forward. Do not generalise one
product's unbacked behavior to all products.

`DOUBLE_TRIO` is present in the Zero rule set. Its tote-scheme unbacked rule
shares the net betting pool among backed winning combinations when some winning
combinations are backed; if all winning combinations are unbacked, the net
betting pool is carried forward as jackpot to the next `DOUBLE_TRIO` betting
pool unless otherwise decided by Singapore Pools.

Result reporting for jackpot products where no payout is made:

- theoretical winning combination remains visible
- status should be `UNBACKED` or `CARRY_FORWARD` depending on the active model
- declared dividend is `0`
- dividend payable is `0`
- final payout allocation weight is `0`
- pool outcome target is `CARRY_FORWARD` / jackpot
- carried-forward amount should be exposed by the model when jackpot
  implementation is added

Difference from `VOID_REFUND`:

- `VOID_REFUND`: customer stake is refunded and no jackpot is carried forward
- `CARRY_FORWARD` / jackpot: pool is not refunded; no dividend is payable for
  the unbacked winning combination; the eligible net pool amount is carried
  forward to a future pool of the same bet type

Current implementation may not yet support jackpot carry-forward declaration for
these products. Until it does, jackpot fixtures should be disabled or stored as
pending future fixtures and must not be used as active MVP failures.

---

## 12. Future Test Plan

The next implementation step is to extend local-only fixture tests under:

- `src/test/resources/dividend/local/local-win-simple.json`
- `src/test/resources/dividend/local/local-place-simple.json`
- `src/test/resources/dividend/local/local-forecast-simple.json`
- `src/test/resources/dividend/local/local-place-forecast-simple.json`
- `src/test/resources/dividend/local/local-tierce-simple.json`
- `src/test/resources/dividend/local/local-fraction-rounding.json`
- `src/test/resources/dividend/local/local-minimum-dividend-topup.json`

Additional active FORECAST fixture plan:

- `src/test/resources/dividend/local/unbacked/local-forecast-unbacked-normal-fallback-1st-3rd.json`
- `src/test/resources/dividend/local/unbacked/local-forecast-unbacked-normal-fallback-2nd-3rd.json`
- `src/test/resources/dividend/local/unbacked/local-forecast-all-fallback-unbacked-void-refund.json`
- `src/test/resources/dividend/local/dead-heat/local-forecast-deadheat-first-two-backed.json`
- `src/test/resources/dividend/local/dead-heat/local-forecast-deadheat-second-two-backed.json`

Additional TIERCE fixture plan:

Active, backed calculation fixtures:

- `src/test/resources/dividend/local/local-tierce-simple-backed.json`
- `src/test/resources/dividend/local/dead-heat/local-tierce-deadheat-first-two-backed.json`
- `src/test/resources/dividend/local/dead-heat/local-tierce-deadheat-third-two-backed.json`

Pending jackpot fixtures:

- `src/test/resources/dividend/local/jackpot/local-tierce-unbacked-winning-combo-carry-forward-pending.json`
- `src/test/resources/dividend/local/jackpot/local-trio-unbacked-winning-combo-carry-forward-pending.json`
- `src/test/resources/dividend/local/jackpot/local-quartet-unbacked-winning-combo-carry-forward-pending.json`
- `src/test/resources/dividend/local/jackpot/local-quadro-unbacked-winning-combo-carry-forward-pending.json`
- `src/test/resources/dividend/local/jackpot/local-triple-trio-unbacked-winning-combo-carry-forward-pending.json`

Pending jackpot fixtures should document that the theoretical winning
combination remains visible, no payable dividend is produced, the pool is not
void/refunded, and the target pool outcome is `CARRY_FORWARD` / jackpot. They
must remain disabled or pending until jackpot/carry-forward implementation is
explicitly in scope.

Each fixture should include:

- accepted bet data
- race result
- bet type / pool type
- commission / takeout rate
- rounding policy
- optional local minimum-dividend policy
- expected winning selections
- expected winning units
- expected gross investment, refund amount, net investment, and net pool
- expected raw dividend
- expected declared dividend
- expected dividend payable
- expected fraction
- expected subsidy/top-up
- expected settlement totals

---

## 13. Worked Examples

### 13.1 Win Pool Example
- Pool = $100,000
- Commission = 15% = $15,000
- Refunds = $0
- Net Pool = $85,000
- Total Winning Units = 2,000

Dividend:
- Raw Dividend = `85,000 / 2,000 = 42.50`
- Declared Dividend = `$42` per `$1`

`$5` bet returns: `$42 × 5 = $210`

---

### 13.2 Place Pool Example
- Pool = $60,000
- Commission = $9,000 (15%)
- Net Pool = $51,000
- Three horses placed (1st, 2nd, 3rd).
- Total Winning Units:
    - Horse A: 1,200
    - Horse B: 800
    - Horse C: 1,000

Per-horse dividend:
- Horse A raw = `51,000 / 3 / 1,200 = 14.166...` -> declared `$14`
- Horse B raw = `51,000 / 3 / 800 = 21.25` -> declared `$21`
- Horse C raw = `51,000 / 3 / 1,000 = 17.00` -> declared `$17`

---

### 13.3 Dead Heat Example
- Pool = $40,000
- Commission = $6,000 (15%)
- Net Pool = $34,000
- Two horses dead heat for Win.
- Total Winning Units = 1,500

Effective Winning Units = 1,500 × 2 = 3,000

Dividend:
- Raw Dividend = `34,000 / 3,000 = 11.33...`
- Declared Dividend = `$11`

---

### 13.4 Exotic Bet (Trio)
- Pool = $20,000
- Commission = $3,000 (15%)
- Net Pool = $17,000
- Winning Combination Units = 400

Dividend:
- Raw Dividend = `17,000 / 400 = 42.50`
- Declared Dividend = `$42` per `$1`

---

## 14. Versioning of Settlement Rules

- Settlement formulas are **snapshotted** at settlement time.
- Each bet settlement record stores:
    - Applied formula version
    - Commission rate
    - Rounding policy
- This ensures re-settlement produces identical results, even if rules evolve later.

### 14.1 Dividend Result Row Persistence TODO

Current LOCAL_CALCULATED MVP stores declaration result rows in
`settlement_declared_dividend.result_rows VARCHAR(8000)`. This is acceptable for
the current MVP fixture set only.

Future TCE, QTT, and complex dead-heat expansion should replace the compact
string column with a normalized table:

`settlement_declared_dividend_result_line`

This avoids VARCHAR size limits, delimiter escaping concerns, compact-string
parsing fragility, and supports richer reporting and audit queries.

---

## 15. References
- `BET-RULES.md` — high-level bet types and validations.
- `rounding-rules.md` — rounding strategy details.
- ADR-003 — Settlement Formula Standardization.
- `docs/contracts/dividends/ROUNDING-POLICY.md` — active rounding policy.
- `src/test/resources/dividend/local/` — committed LOCAL_CALCULATED validation fixtures.
