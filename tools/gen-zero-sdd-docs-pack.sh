#!/usr/bin/env bash
set -euo pipefail

OUT_DIR="docs"
ZIP_NAME="zero-sdd-docs-pack.zip"

# Clean only the subfolders we are generating (safe-ish)
mkdir -p "$OUT_DIR"
mkdir -p "$OUT_DIR/rules/deductions" "$OUT_DIR/rules/settlement" "$OUT_DIR/rules/wallet"
mkdir -p "$OUT_DIR/schemas/deductions"
mkdir -p "$OUT_DIR/contracts/events"
mkdir -p "$OUT_DIR/test-vectors/deductions"
mkdir -p "$OUT_DIR/adr"

cat > "$OUT_DIR/README_SDD_PACK.md" <<'EOF'
# Zero Project SDD / Rules Pack (Consolidated)

This pack consolidates the SDD-oriented documents produced in the discussion.

## Deductions
- docs/rules/deductions/deduction-policy-resolution.md
- docs/schemas/deductions/deduction-schedule.yaml
- docs/schemas/deductions/deduction-override.yaml
- docs/test-vectors/deductions/deduction-resolution.vectors.yaml
- docs/adr/ADR-0xx-deduction-schedule-versioning.md
- docs/contracts/events/pool-closed.yaml (v2)

## Settlement / Dividends / Rectification
- docs/rules/settlement/dividend-calculation-truth-table.md
- docs/rules/settlement/rectification-and-dividend-versioning.md
- docs/rules/settlement/settlement-state-machine.md
- docs/contracts/events/race-result-corrected.yaml
- docs/contracts/events/dividend-declared.yaml (v2)
- docs/contracts/events/bet-adjustment-computed.yaml

## Wallet Recovery (Option B)
- docs/rules/wallet/recovery-policy.md
- docs/rules/wallet/withdrawal-gating.md
- docs/adr/ADR-0xy-rectification-recovery-policy-option-b.md
- docs/contracts/events/receivable-created.yaml
- docs/contracts/events/receivable-reduced.yaml
- docs/contracts/events/receivable-settled.yaml
EOF

cat > "$OUT_DIR/rules/deductions/deduction-policy-resolution.md" <<'EOF'
# Deduction Policy Resolution (Commission / Tax / Levy)

This document defines how Zero resolves the applicable deduction policy for a pool at the time the pool is **closed**.

## Why this exists
Deductions are NOT fixed per bet type:
- configurable per meeting
- configurable per product
- may be subject to promotional overrides

Therefore deduction logic must be:
- deterministic (same inputs => same applied rule)
- auditable (we can prove which rule was applied)
- version-pinned (historical pools must not change if configs change later)

## Definitions
- **DeductionSchedule**: a versioned set of deduction rules scoped by product and optionally by meeting.
- **DeductionOverride**: a time-windowed rule override that takes precedence over schedules.
- **AppliedDeductionRef** (pinned at pool close):
  - scheduleId
  - scheduleVersion
  - overrideId (optional)

## Resolution inputs
At pool close time, resolve using:
- meetingId
- productId
- betType (or poolType)
- poolCloseTime (operator time; use the same “race clock” convention across services)

## Precedence order (highest first)
1. Active Override matching (meetingId, productId, betType) **AND** poolCloseTime within override window.
2. Meeting-specific Active Schedule matching (meetingId, productId) **AND** effective at poolCloseTime.
3. Product-default Active Schedule matching (productId) **AND** effective at poolCloseTime.
4. Global default Active Schedule (no meetingId, no productId) **AND** effective at poolCloseTime.

If nothing matches, pool close must fail with `CONFIG_NOT_FOUND`.

## Effective-time semantics
Applicable iff:
- `effectiveFrom <= poolCloseTime < effectiveTo` (or effectiveTo absent)

Overlapping effective windows for the same scope are a configuration error.

## Deduction application semantics
Each rule line defines:
- commissionRate
- taxRate (optional)
- levyRate (optional)
- applyOrder:
  - TAKEOUT_INCLUSIVE (single takeout rate; tax/levy embedded)
  - COMMISSION_THEN_TAX
  - TAX_THEN_COMMISSION
- optional rounding for deduction amounts (default: keep high precision)

### Recommended calculation
Use BigDecimal with high scale (>= 8) for intermediate values.
Do not round gross or net pools prematurely.

**TAKEOUT_INCLUSIVE**
- `netPool = grossPool * (1 - takeoutRate)`

**COMMISSION_THEN_TAX**
- `commission = grossPool * commissionRate`
- `taxBase    = grossPool - commission`
- `tax        = taxBase * taxRate`
- `netPool    = grossPool - commission - tax`

**TAX_THEN_COMMISSION**
- `tax            = grossPool * taxRate`
- `commissionBase = grossPool - tax`
- `commission     = commissionBase * commissionRate`
- `netPool        = grossPool - tax - commission`

## Output: what must be pinned at pool close
Pool Service must persist and publish:
- grossPool
- deductionBreakdown (commissionAmount, taxAmount, levyAmount, other)
- netPool
- appliedDeductionRef (scheduleId, scheduleVersion, overrideId?)

Settlement Service consumes netPool from PoolClosed as an economic fact and must not recompute deductions.
EOF

cat > "$OUT_DIR/schemas/deductions/deduction-schedule.yaml" <<'EOF'
schema: DeductionSchedule
version: 1
description: >
  Versioned deduction schedule scoped by product and optionally meeting.
  Defines commission/tax/levy rates and application order per bet type.

fields:
  scheduleId: { type: string, required: true, example: "DS-2026-03-KRANJI-HR" }
  scheduleVersion: { type: integer, required: true, example: 3 }
  status: { type: enum, required: true, values: [DRAFT, ACTIVE, RETIRED] }

  productId:
    type: string
    required: false
    description: "If absent, schedule is global default."
    example: "HORSE_RACING"

  meetingId:
    type: string
    required: false
    description: "If present, schedule applies only to that meeting."
    example: "MEET-2026-03-15-KRANJI"

  currency: { type: string, required: true, example: "SGD" }

  effectiveFrom: { type: datetime, required: true, example: "2026-03-15T00:00:00+08:00" }
  effectiveTo:   { type: datetime, required: false }

  rules:
    type: array
    required: true
    items: DeductionRule

types:
  DeductionRule:
    description: "Per bet type (pool type) deduction rule."
    fields:
      betType: { type: string, required: true, example: "WIN" }

      applyOrder:
        type: enum
        required: true
        values: [TAKEOUT_INCLUSIVE, COMMISSION_THEN_TAX, TAX_THEN_COMMISSION]

      commissionRate:
        type: decimal
        required: true
        description: "Decimal string in [0,1). If TAKEOUT_INCLUSIVE, interpret as takeoutRate."
        example: "0.17"

      taxRate:  { type: decimal, required: false, example: "0.00" }
      levyRate: { type: decimal, required: false, example: "0.00" }

constraints:
  - "effectiveFrom < effectiveTo (if effectiveTo present)"
  - "No overlapping ACTIVE schedules for same scope (productId, meetingId) and betType"
  - "Rates must be >= 0 and < 1"
EOF

cat > "$OUT_DIR/schemas/deductions/deduction-override.yaml" <<'EOF'
schema: DeductionOverride
version: 1
description: >
  Time-windowed override (promo/exception) that supersedes schedules for a specific
  meeting + product + bet type.

fields:
  overrideId: { type: string, required: true, example: "DO-2026-03-WIN-PROMO" }
  status: { type: enum, required: true, values: [DRAFT, ACTIVE, RETIRED] }

  meetingId: { type: string, required: true, example: "MEET-2026-03-15-KRANJI" }
  productId: { type: string, required: true, example: "HORSE_RACING" }
  betType:   { type: string, required: true, example: "WIN" }

  effectiveWindow:
    type: object
    required: true
    fields:
      start: { type: datetime, required: true, example: "2026-03-15T12:00:00+08:00" }
      end:   { type: datetime, required: true, example: "2026-03-15T18:00:00+08:00" }

  applyOrder:
    type: enum
    required: true
    values: [TAKEOUT_INCLUSIVE, COMMISSION_THEN_TAX, TAX_THEN_COMMISSION]

  commissionRate: { type: decimal, required: true, example: "0.15" }
  taxRate:        { type: decimal, required: false, example: "0.00" }
  levyRate:       { type: decimal, required: false, example: "0.00" }

constraints:
  - "effectiveWindow.start < effectiveWindow.end"
  - "No overlapping ACTIVE overrides for same (meetingId, productId, betType)"
  - "Rates must be >= 0 and < 1"
EOF

cat > "$OUT_DIR/contracts/events/pool-closed.yaml" <<'EOF'
schema: PoolClosed
version: 2
description: >
  Emitted when a pool closes. Includes economic facts pinned for settlement:
  gross pool, deductions applied, net pool, and applied deduction reference.

fields:
  eventId:     { type: string, required: true }
  occurredAt:  { type: datetime, required: true }

  poolId:      { type: string, required: true }
  raceId:      { type: string, required: true }
  meetingId:   { type: string, required: true }
  productId:   { type: string, required: true }
  betType:     { type: string, required: true }
  closeTime:   { type: datetime, required: true }

  grossPool:   { type: money, required: true }

  appliedDeduction:
    type: object
    required: true
    fields:
      scheduleId:      { type: string, required: true }
      scheduleVersion: { type: integer, required: true }
      overrideId:      { type: string, required: false }

  deductionBreakdown:
    type: object
    required: true
    fields:
      commissionAmount: { type: money, required: true }
      taxAmount:        { type: money, required: false }
      levyAmount:       { type: money, required: false }
      otherAmount:      { type: money, required: false }

  netPool:     { type: money, required: true }

notes:
  - "Settlement must not recompute netPool; consume it as economic fact."
EOF

cat > "$OUT_DIR/test-vectors/deductions/deduction-resolution.vectors.yaml" <<'EOF'
cases:
  - name: "Override wins over meeting schedule"
    input:
      meetingId: "MEET-2026-03-15-KRANJI"
      productId: "HORSE_RACING"
      betType: "WIN"
      poolCloseTime: "2026-03-15T13:00:00+08:00"
      available:
        overrides:
          - overrideId: "DO-2026-03-WIN-PROMO"
            status: "ACTIVE"
            meetingId: "MEET-2026-03-15-KRANJI"
            productId: "HORSE_RACING"
            betType: "WIN"
            effectiveWindow:
              start: "2026-03-15T12:00:00+08:00"
              end:   "2026-03-15T18:00:00+08:00"
            applyOrder: "TAKEOUT_INCLUSIVE"
            commissionRate: "0.15"
        schedules:
          - scheduleId: "DS-2026-03-KRANJI-HR"
            scheduleVersion: 3
            status: "ACTIVE"
            meetingId: "MEET-2026-03-15-KRANJI"
            productId: "HORSE_RACING"
            effectiveFrom: "2026-03-15T00:00:00+08:00"
            rules:
              - betType: "WIN"
                applyOrder: "TAKEOUT_INCLUSIVE"
                commissionRate: "0.17"
    expected:
      appliedDeductionRef:
        scheduleId: "DS-2026-03-KRANJI-HR"
        scheduleVersion: 3
        overrideId: "DO-2026-03-WIN-PROMO"
      resolvedRule:
        applyOrder: "TAKEOUT_INCLUSIVE"
        commissionRate: "0.15"
EOF

cat > "$OUT_DIR/adr/ADR-0xx-deduction-schedule-versioning.md" <<'EOF'
# ADR-0xx: Deductions are Meeting/Product Configurable with Version Pinning

## Status
Proposed

## Decision
Pool Service resolves and pins applied deductions at pool close time using precedence:
Override > Meeting Schedule > Product Default > Global Default.

PoolClosed carries:
- grossPool
- deductionBreakdown
- netPool
- appliedDeductionRef (scheduleId, scheduleVersion, overrideId?)
EOF

cat > "$OUT_DIR/rules/settlement/dividend-calculation-truth-table.md" <<'EOF'
# Dividend Calculation Truth Table

Assumptions for MVP:
- NetPool is computed by Pool Service and published in PoolClosed (pinned).
- Dividend is declared by Settlement Service.
- Rounding: truncate to nearest $1 (floor).

## Core formula
DividendPerUnit = Floor( NetPool / TotalWinningUnits )
Payout = Floor( StakeUnits × DividendPerUnit )

## Rectification scenario
- Result corrected ⇒ new dividendVersion
- Settlement emits BetAdjustmentComputed deltas
- Wallet handles negative deltas via receivables (Option B)
EOF

cat > "$OUT_DIR/rules/settlement/rectification-and-dividend-versioning.md" <<'EOF'
# Rectification & Dividend Versioning (Recalculation on Correction)

Dividends are recalculated on official correction. Declarations are versioned and never overwritten.

## Negative delta handling (MVP): Option B
- Wallet creates a receivable for abs(delta)
- Withdrawals blocked until receivable settled
- Future credits reduce receivables first (oldest-first)
EOF

cat > "$OUT_DIR/rules/settlement/settlement-state-machine.md" <<'EOF'
# Settlement State Machine (Versioned)

Per (raceId, poolId):

OPEN
→ CLOSED (PoolClosed received)
→ RESULTED (RaceResultPublished v1 received)
→ DIVIDEND_DECLARED (DividendDeclared v1)
→ SUPERSEDED (RaceResultCorrected v2 received)
→ DIVIDEND_DECLARED (DividendDeclared v2)
→ ADJUSTED (BetAdjustmentComputed emitted for impacted bets)
EOF

cat > "$OUT_DIR/contracts/events/race-result-corrected.yaml" <<'EOF'
schema: RaceResultCorrected
version: 1
description: >
  Emitted when official race result is corrected. Carries a new resultVersion and full corrected result payload.

fields:
  eventId:    { type: string, required: true }
  occurredAt: { type: datetime, required: true }
  raceId:     { type: string, required: true }
  meetingId:  { type: string, required: true }
  resultVersion: { type: integer, required: true }

  correctedReason:
    type: enum
    required: true
    values: [ORDER_CHANGE, DEAD_HEAT_REVISION, NON_STARTER_RULING, OTHER]

  result:
    type: object
    required: true
    fields:
      placings: { type: array, required: true, items: "Placing" }

types:
  Placing:
    fields:
      position: { type: integer, required: true }
      runners:  { type: array, required: true, items: string }
EOF

cat > "$OUT_DIR/contracts/events/dividend-declared.yaml" <<'EOF'
schema: DividendDeclared
version: 2
description: >
  Declares dividend for a pool. Versioned declarations allow recalculation on rectification.

fields:
  eventId:    { type: string, required: true }
  occurredAt: { type: datetime, required: true }
  raceId:     { type: string, required: true }
  poolId:     { type: string, required: true }
  meetingId:  { type: string, required: true }
  productId:  { type: string, required: true }
  betType:    { type: string, required: true }

  resultVersion:   { type: integer, required: true }
  dividendVersion: { type: integer, required: true }

  netPool: { type: money, required: true }

  appliedDeduction:
    type: object
    required: true
    fields:
      scheduleId:      { type: string, required: true }
      scheduleVersion: { type: integer, required: true }
      overrideId:      { type: string, required: false }

  declaredDividendPerUnit: { type: money, required: true }
  rounding: { type: string, required: true, example: "FLOOR_TO_1_DOLLAR" }

  status:
    type: enum
    required: true
    values: [DECLARED, SUPERSEDED]
EOF

cat > "$OUT_DIR/contracts/events/bet-adjustment-computed.yaml" <<'EOF'
schema: BetAdjustmentComputed
version: 1
description: >
  Emitted when a dividend version changes and per-bet payout deltas are computed.

fields:
  eventId:    { type: string, required: true }
  occurredAt: { type: datetime, required: true }

  betId:      { type: string, required: true }
  ticketId:   { type: string, required: false }
  accountId:  { type: string, required: false }

  raceId:     { type: string, required: true }
  poolId:     { type: string, required: true }

  fromDividendVersion: { type: integer, required: true }
  toDividendVersion:   { type: integer, required: true }

  oldPayout: { type: money, required: true }
  newPayout: { type: money, required: true }
  delta:     { type: money, required: true }

  reason:
    type: enum
    required: true
    values: [RESULT_RECTIFIED, OTHER]

idempotency:
  key: "betId+poolId+fromDividendVersion+toDividendVersion"
EOF

cat > "$OUT_DIR/rules/wallet/recovery-policy.md" <<'EOF'
# Recovery Policy for Negative Adjustments (Rectification)

## Decision (MVP): Option B — Receivable + Withdrawal Block
- Create a receivable for abs(negative delta)
- Do not auto-debit immediately
- Block withdrawals until receivable is settled
- Allocate future credits to receivables first (oldest first)
EOF

cat > "$OUT_DIR/rules/wallet/withdrawal-gating.md" <<'EOF'
# Withdrawal Gating with Receivables

If wallet has active receivables total > 0:
- withdrawals are blocked (MVP)

Unblock when total receivable == 0.

Reject reason: WITHDRAWAL_BLOCKED_RECEIVABLE.
EOF

cat > "$OUT_DIR/adr/ADR-0xy-rectification-recovery-policy-option-b.md" <<'EOF'
# ADR-0xy: Rectification Recovery Policy Uses Receivables (Option B)

## Status
Accepted

## Decision
Create receivables for negative deltas and block withdrawals until recovered.
EOF

cat > "$OUT_DIR/contracts/events/receivable-created.yaml" <<'EOF'
schema: ReceivableCreated
version: 1
description: >
  Emitted when a receivable is created to recover an overpayment due to settlement rectification.

fields:
  eventId:    { type: string, required: true }
  occurredAt: { type: datetime, required: true }

  receivableId: { type: string, required: true }
  accountId:    { type: string, required: true }
  walletId:     { type: string, required: true }

  amount:   { type: money, required: true }
  currency: { type: string, required: true }

  source:
    type: object
    required: true
    fields:
      betId: { type: string, required: true }
      raceId: { type: string, required: true }
      poolId: { type: string, required: true }
      fromDividendVersion: { type: integer, required: true }
      toDividendVersion:   { type: integer, required: true }
      adjustmentEventId:   { type: string, required: true }

  status: { type: enum, required: true, values: [ACTIVE] }

idempotency:
  key: "walletId+betId+poolId+fromDividendVersion+toDividendVersion"
EOF

cat > "$OUT_DIR/contracts/events/receivable-reduced.yaml" <<'EOF'
schema: ReceivableReduced
version: 1
description: >
  Emitted when an incoming credit is allocated to reduce an active receivable.

fields:
  eventId:    { type: string, required: true }
  occurredAt: { type: datetime, required: true }

  receivableId: { type: string, required: true }
  walletId:     { type: string, required: true }

  appliedAmount: { type: money, required: true }
  remainingAmount: { type: money, required: true }

  allocationSource:
    type: object
    required: true
    fields:
      transactionId: { type: string, required: true }
      type: { type: enum, required: true, values: [WINNING_CREDIT, TOPUP, ADJUSTMENT_CREDIT, OTHER] }
EOF

cat > "$OUT_DIR/contracts/events/receivable-settled.yaml" <<'EOF'
schema: ReceivableSettled
version: 1
description: >
  Emitted when a receivable reaches zero and is considered settled.

fields:
  eventId:    { type: string, required: true }
  occurredAt: { type: datetime, required: true }

  receivableId: { type: string, required: true }
  walletId:     { type: string, required: true }
  settledAt:    { type: datetime, required: true }
EOF

# Build zip
rm -f "$ZIP_NAME"
zip -r "$ZIP_NAME" docs >/dev/null
echo "Created: $ZIP_NAME"