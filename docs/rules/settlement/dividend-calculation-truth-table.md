# Dividend Calculation Truth Table

Zero Project -- Settlement Service

This document defines the authoritative dividend calculation logic for
the Zero system, including normal settlement, dead heat, unbacked pools,
insufficient finishers, jackpot handling, rounding rules, and
rectification (recalculation).

------------------------------------------------------------------------

## 1. Core Economic Assumptions

-   **Pool Service** computes and publishes:
    -   grossPool
    -   deductionBreakdown
    -   netPool
    -   appliedDeductionRef
-   **Settlement Service**:
    -   Consumes netPool as economic fact
    -   Applies result logic
    -   Declares dividend
    -   Handles rectification via versioning
-   **Jackpot / carry-forward commission rule**:
    -   Commission applies to new betting turnover only
    -   Outgoing jackpot is already net of source-race commission
    -   Incoming jackpot is added to the receiving pool's available dividend
        pool and is not commissioned again
    -   Declared added money is not customer betting turnover
-   **Rounding Rule (MVP)**:
    -   Dividend per unit: round down to nearest whole dollar
    -   Payout: round down to nearest whole dollar
    -   Canonical source: `docs/contracts/dividends/ROUNDING-POLICY.md`

All internal calculations must use high precision decimal (BigDecimal
scale ≥ 8).

------------------------------------------------------------------------

## 2. Standard Dividend Formula

DividendPerUnit = FloorToWholeDollar( NetPool / TotalWinningUnits )
Payout = FloorToWholeDollar( StakeUnits × DividendPerUnit )

Where:

-   NetPool = PoolClosed.netPool
-   TotalWinningUnits = sum of all winning combinations
-   `FloorToWholeDollar`: truncate fractional currency below the whole unit

------------------------------------------------------------------------

## 3. Primary Scenario Matrix

  ----------------------------------------------------------------------------------
Case   Winning      Dead Heat Insufficient         Unbacked   Jackpot   Outcome
Units                  Finishers
  ------ ------------ --------- -------------------- ---------- --------- ----------
A1     \>0          No        No                   No         No        Standard
dividend

A2     \>0          Yes       No                   No         No        Dead heat
split
before
division

A3     0            No        No                   Yes        Yes       Carry
NetPool

A4     N/A          N/A       Yes                  N/A        N/A       Refund
(per bet
type rule)

A5     \>0          Yes       Yes                  No         No        Apply
finisher
rule first

A6     \>0          No        No                   No         Tiered    Split pool
by tier
first
  ----------------------------------------------------------------------------------

------------------------------------------------------------------------

## 4. Dead Heat Handling

Dead heat must be applied before rounding.

If N runners tie for a placing that determines dividend:

EffectiveNetPool = NetPool / N
DividendPerUnit = FloorToWholeDollar( EffectiveNetPool / WinningUnits )

Notes:

-   For WIN pool: tie for 1st → divide pool by number tied.
-   For PLA: split only affected placing portion.
-   For FCT/TCE/QTT: permutation-based split required.
-   Order-sensitive pools require combinatorial recalculation.

------------------------------------------------------------------------

## 5. Unbacked Winner

If:

TotalWinningUnits = 0

Then:

-   Dividend = NONE
-   CarryForwardAmount:

```text
carriedForwardAmount =
    currentRaceNetPool
  + declaredAddedMoney
  + incomingCarryForwardAmount
```

Important:

-   Do NOT reapply commission next race.
-   Carry forward NET amount only.

------------------------------------------------------------------------

## 6. Insufficient Finishers

Occurs when finishers \< required positions.

Bet Type   Required Finishers   If Not Met
  ---------- -------------------- ------------
WIN        1                    Refund
FCT        2                    Refund
TCE/TRO    3                    Refund
QTT        4                    Refund

Some multi-leg bets may substitute favourite instead of refund. Policy
must be explicit per bet type.

------------------------------------------------------------------------

## 7. Jackpot Logic

If unbacked:

```text
carriedForwardAmount =
    currentRaceNetPool
  + declaredAddedMoney
  + incomingCarryForwardAmount
```

This target behavior applies to jackpot products such as TCE/TRO/QDO/QTT/TTR
when the winning combination is unbacked. Double Trio also carries forward as
jackpot when all winning combinations are unbacked. Do not model all-unbacked
TCE, TRO, QDO, QTT, TTR, or Double Trio outcomes as local void/refund.

Current Zero LOCAL_CALCULATED implementation work is completing QTT coverage.
QDO / Quadro, Double Trio / DTR, and Triple Trio / TTR are intentionally
deferred. If encountered before implementation, they should be treated as
unsupported or pending jackpot products, not silently settled as void/refund.

Carry-forward target follows tote scheme Clause 3.14: same bet type, next
scheduled race in the same meeting, then next scheduled race in the same zone if
the meeting has ended, otherwise the externally announced / determined target.

If partially unbacked tiered pool:

1.  Allocate winning tier portion.
2.  Carry unallocated tier portion.

Jackpot carry-forward must not re-trigger commission deduction.

Receiving-race dividend pool:

```text
availableDividendPool =
    currentRaceNetPool
  + incomingCarryForwardAmount
  + declaredAddedMoney
```

Do not calculate commission from:

```text
grossInvestment
+ incomingCarryForwardAmount
+ declaredAddedMoney
```

Commission is calculated from new turnover only:

```text
commissionBase =
    grossInvestment
  - refundAmount

commission =
    commissionBase × commissionRate

currentRaceNetPool =
    commissionBase
  - commission
```

------------------------------------------------------------------------

## 8. Rounding Order (Critical)

Correct sequence:

GrossPool\
→ Deduction (commission/tax)\
→ NetPool\
→ DeadHeatSplit\
→ Divide by WinningUnits\
→ Round dividend down to whole dollar\
→ Multiply by stake\
→ Round payout down to whole dollar

Never round before dead heat split.

------------------------------------------------------------------------

## 9. Rectification (Recalculation on Correction)

When RaceResultCorrected is received:

1.  Recompute dividends using same NetPool.
2.  Increment dividendVersion.
3.  Compare payouts per bet.

Delta = payout(new) − payout(old)

If delta \> 0: → Additional payout

If delta \< 0: → Create Receivable (Recovery Policy Option B) → Block
withdrawals until recovered

Dividends are versioned and never overwritten.

------------------------------------------------------------------------

## 10. Settlement State Lifecycle (Simplified)

OPEN\
→ CLOSED (PoolClosed received)\
→ RESULTED (ResultVersion 1)\
→ DIVIDEND_DECLARED (DividendVersion 1)\
→ RESULT_CORRECTED\
→ DIVIDEND_DECLARED (DividendVersion 2)\
→ ADJUSTMENTS_APPLIED

------------------------------------------------------------------------

## 11. Audit Requirements

Every DividendDeclared must reference:

-   raceId
-   poolId
-   resultVersion
-   dividendVersion
-   appliedDeductionRef
-   rounding policy

Every adjustment must reference:

-   fromDividendVersion
-   toDividendVersion
-   betId

All historical versions remain immutable.

------------------------------------------------------------------------

End of document.
