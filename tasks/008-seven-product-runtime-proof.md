# Task 008: Seven-Product Runtime Proof

## Status
Completed on 2026-03-14.

## Goal
Prove the bounded horse-racing MVP showcase products end to end in runtime: `WIN`, `PLA`, `FCT`, `PFT`, `TCE`, `TRO`, and `QTT`.

## Scope
- Runtime proof for the bounded showcase set only
- Product-specific bet placement, result, dividend, settlement, and wallet verification
- No expansion to full horse-race product coverage beyond the agreed seven

## Source Of Truth
1. `docs/architecture/MVP-BOUNDARY.md`
2. `docs/architecture/CODEX-TARGET-HEADLESS-MVP.md`
3. `docs/deployment/HORSE-RACING-MVP-DEMO.md`
4. `docs/design/domain/rules/bet-rules.md`
5. `docs/rules/horse-race/10-bet-types/`

## Deliverables
- Executable bounded runtime dataset for `WIN`, `PLA`, `FCT`, `PFT`, `TCE`, `TRO`, and `QTT`
- Verified dividend declaration for each showcased product
- Verified settlement outcome for each showcased product
- Verified wallet effect for each showcased product
- Recorded evidence set suitable for the MVP demo pack

## Verification
- bounded runtime execution using the current MVP scripts or an expanded showcase script
- ticket, pool, settlement, and wallet query checks for each showcased product
- event-trail verification across wagering, pool, dividend, settlement, and wallet topics

## Stop Conditions
- Product rule ambiguity that prevents defensible expected outcomes
- Approval-required action
- Unrepairable runtime failure in the bounded stack
- Canonical rounding policy not yet aligned

## Residual Risks
- Passing this slice proves only the bounded showcase set, not the full horse-race product catalog.
- Product-specific dead-heat, bracketed-runner, and insufficient-finisher variants may still need later proof outside the first MVP demo run.

## Progress Notes
- The whole-dollar rounding baseline was reworked so the INT-001 happy path still produces a positive winning payout under the canonical rounding rule.
- `dividend-service` now has focused winning-selection coverage for the showcase products:
  - `WIN`
  - `PLACE`
  - `FORECAST`
  - `PLACE_FORECAST`
  - `TIERCE`
  - `TRIO`
  - `QUARTET`
- The bounded showcase runner now lives in `scripts/run_mvp_showcase_products.sh`.
- First live runner defect found and fixed: JSON request bodies written to host `/tmp` could not be passed as `curl -d @file` through the `curlimages/curl` sidecar container, so the script now sends inline JSON bodies instead.
- Second live runner defect found and fixed: exotic product winner stakes were set to `5`, which violated the live `unitPrice=2` rule for `FORECAST`, `PLACE_FORECAST`, `TIERCE`, `TRIO`, and `QUARTET`; the showcase dataset now uses valid `2`-unit winning stakes for those products.
- Third live runtime defect found and fixed: `dividend-service` would drop late-arriving pool snapshots after the first declaration because it did not retain the published race result long enough for all pools; pending race results are now preserved so all seven showcase pools declare dividends and settle.

## Verification Outcome
- `bash scripts/run_mvp_showcase_products.sh` completed successfully on 2026-03-14.
- All seven showcase products reached end-to-end settlement:
  - `WIN` pool `1adf737a-0931-4173-b3b9-4cfe1c4d98df`
  - `PLA` pool `fa759b75-f365-49d3-b3b2-f5ad3b15e7ae`
  - `FCT` pool `08ab0c39-91d3-4af3-83c2-e3c08b708002`
  - `PFT` pool `2f3698af-b565-476c-a148-bcf5ca85ac98`
  - `TCE` pool `52dcfd5d-9b1e-4309-89fc-02c26aa20fd3`
  - `TRO` pool `ccd7c9cf-bbde-46e4-9b9d-78759275c688`
  - `QTT` pool `542ad3e8-9087-449c-9a06-93dc412de44b`
- Race used for the bounded runtime proof: `1c6ed90d-d445-4972-8067-86b09833ed9b`.
- Verification covered bet placement, pool registration, result publication, dividend declaration, settlement projection, and wallet artifact checks for all seven products.
