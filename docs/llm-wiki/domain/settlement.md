# Settlement

## Current Dividend Basis

Settlement uses declared local dividends produced from the `LOCAL_CALCULATED`
flow. It does not currently model commingling, host-declared dividends, STC
dividends, or imported official dividends as MVP behavior.

## Rule source hierarchy

1. Tote scheme / official game rules
   - Canonical source for product rules.
   - Authoritative for bet type definitions, winning selection derivation, dead
     heat behavior, unbacked selection behavior, jackpot / carry-forward,
     refund, insufficient finishers, void races, and product-specific
     exceptions.
2. Dividend calculation spreadsheet
   - Worked examples / golden-master style validation aid.
   - Must not override the tote scheme.
   - If spreadsheet behavior appears to conflict with the tote scheme, raise an
     open question and follow the tote scheme unless business explicitly
     confirms otherwise.
3. LLM-wiki / project documentation
   - Engineering interpretation of the tote scheme for Zero.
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

## Settlement Calculation

For each pool:

1. Derive winning selections from race result and bet type.
2. Derive winning units from accepted, non-refunded local bets.
3. Calculate net investment and net pool after refund and takeout.
4. Resolve theoretical allocation weights from product and dead-heat rules.
5. Resolve backed/unbacked winning selections and re-normalise where the product
   rule says backed winners share the pool.
6. Allocate net pool using final payout allocation weights.
7. Calculate raw dividend and declared dividend.
8. Settle each winning bet from declared dividend.

For jackpot / carry-forward products, commission applies only to new betting
turnover:

- incoming carry-forward money is already net of source-race commission
- declared added money is not customer betting turnover

```text
commissionBase =
    grossInvestment
  - refundAmount

currentRaceNetPool =
    commissionBase
  - commission

availableDividendPool =
    currentRaceNetPool
  + incomingCarryForwardAmount
  + declaredAddedMoney
```

Do not treat incoming jackpot as part of gross investment, and do not deduct
commission from it again.

Carry-forward target resolution is separate from dividend calculation. A
`CARRY_FORWARD` dividend declaration exposes the amount and empty payable map;
an application/domain service should later resolve the target using the same bet
type, next scheduled race in the same meeting, then next scheduled race in the
same zone. Unsupported meeting / zone mappings remain pending for external
announcement / determination. Do not put target lookup inside
`DividendCalculator` or `LocalCalculatedDividendPolicy`.

Settlement terminology:

- `theoreticalWinningSelection`: selection derived from race result and product
  rule; it remains a result winner even when unbacked.
- `backedWinningSelection`: theoretical winner with winning units greater than
  zero, eligible for payout allocation.
- `unbackedWinningSelection`: theoretical winner with zero winning units,
  displayed in results with zero final allocation, zero declared dividend, zero
  payable, and `UNBACKED` status.
- `theoreticalAllocationWeight`: allocation produced by race result and product
  rule before backed/unbacked resolution.
- `finalPayoutAllocationWeight`: allocation used for dividend calculation after
  backed/unbacked resolution.

Result reporting must display all theoretical winners. Payout and settlement use
only payable backed winners after unbacked resolution.

For `PLACE` / `PLA`, backed/unbacked payout resolution is by payable placing
group:

- A placing group is payable if at least one theoretical winner in that group is
  backed.
- Fully unbacked placing groups are excluded from payout allocation.
- Final allocation is re-normalised across payable groups.
- Each payable group's allocation is split across backed selections in that
  group.
- All theoretical winners still appear in result output.

Example `[3-5]-[6-9-10]`:

- `[3,5]` is the 1st/2nd group.
- `[6,9,10]` is the 3rd group.
- If `3`, `6`, and `9` are backed, final allocations are `3=1/2`, `6=1/4`,
  `9=1/4`; `5` and `10` are `UNBACKED`.
- If only `3` and `5` are backed, final allocations are `3=1/2`, `5=1/2`;
  `6`, `9`, and `10` are `UNBACKED`.

For each winning bet:

- `betPayout = declaredDividend * betUnits`

For the pool:

- `settlementTotal = sum of betPayout`
- `fraction = allocatedNetPool - dividendPayable` when allocation covers payable
- `subsidyOrTopUp = dividendPayable - allocatedNetPool` only when local minimum-dividend policy creates an over-allocation

Refunds are separate from dividend payable. Refunded stake is deducted before
net-pool calculation and should not be counted as winning units.

## Extracted Validation Concepts

The original business validation material demonstrated the settlement outputs
that Zero must make explicit in domain fixtures:

- winning selections and winning units
- declared dividends
- dividend payable
- fraction / surplus
- subsidy / top-up when a local minimum dividend requires it
- pool, race, and meeting settlement totals

For current MVP:

- encode validation inputs and expected outputs as explicit JSON fixtures
- keep fixture loading in `src/test`
- keep production settlement independent of Excel, Apache POI, and spreadsheet
  formulas
- treat commingling, STC/host-derived dividends, host top-up, and external
  totalisator settlement as future / out of MVP scope
