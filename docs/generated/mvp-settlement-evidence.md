# MVP Settlement Evidence

## Scenario snapshot
- The readiness gate run used `scripts/run_mvp_randomized_scenario.sh` to spin up the MVP services, seed wallets, place 100 bets per pool, and publish the `3-1-7-5` result for the randomized race. The same script seeds the connectors, closes the pools, and writes the settlement projections that this evidence refers to. The script sets `commissionRate` to `0.0`, so every pool’s net pool equals the gross stake total (no operator commission is retained for this showcase). The commit that captures this behavior is recorded in `scripts/run_mvp_randomized_scenario.sh` at the pool activation block where the payload contains `"commissionRate":0.0` and `"currency":"HKD"` before the pools go `ACTIVE`. ([scripts/run_mvp_randomized_scenario.sh](/home/magcyh/projects/zero-system/scripts/run_mvp_randomized_scenario.sh))
- The scenario summary saved to `/tmp/mvp-random-summary.json` records the GUIDs, number of pools, bets, and accounts used in the run. ([/tmp/mvp-random-summary.json])

## Declared dividends & breakage results
- The post-run assertion suite (via `scripts/run_settlement_vectors.py`) contrasts every bet type against the worked vectors defined in `[docs/tests/settlement-vectors.json](/home/magcyh/projects/zero-system/docs/tests/settlement-vectors.json)`. Those vectors enumerate the canonical net pool, winning-unit counts, expected dividend, and expected breakage for WIN, PLA, FCT, PFT, TCE, TRO, and QTT.
- The executed runtime proof writes `/tmp/settlement-vectors-result.json`, which lists the **actual declared dividends** and **breakage** computed by the running system. Each vector passed, confirming parity with the expected numbers. ([/tmp/settlement-vectors-result.json])

| Bet type | Net pool (vector) | Winning units (vector) | Declared dividend | Breakage | Status |
|---|---|---|---|---|---|
| WIN | 1200 | 83 | 14 | 38 | PASS |
| PLA | 900 | 120 | 7 | 60 | PASS |
| FCT | 640 | 39 | 16 | 16 | PASS |
| PFT | 520 | 41 | 12 | 28 | PASS |
| TCE | 700 | 52 | 13 | 24 | PASS |
| TRO | 480 | 29 | 16 | 16 | PASS |
| QTT | 560 | 36 | 15 | 20 | PASS |

Each row combines the worked net pools/winning units from the vector file with the declared dividend/breakage values that the running system logged in the runtime proof artifact. The proof script reuses the rounding rule described in `docs/deployment/HORSE-RACING-MVP-PAYOUT-SHEET.md`, where declared dividends round down to the nearest whole dollar and breakage is calculated as `net pool - (declared dividend × winning units in pool)`. ([/home/magcyh/projects/zero-system/docs/deployment/HORSE-RACING-MVP-PAYOUT-SHEET.md])

## Sample payout detail (PFT pool)
- `/tmp/mvp-random-settlement-01d03bca-940a-504b-afde-88f21457f31c.json` shows the actual settlement payload returned by the settlement service for the PFT pool. It lists 100 bets, individual payout amounts (e.g., `betId` `daf3f574…` pays `128.00`, `e0731687…` pays `100.00`, `3e733a92…` pays `324.00`, `5475a51b…` pays `80.00`, `0be29ae7…` pays `96.00`, `d56d6daf…` pays `96.00`, `e5c794a9…` pays `30.00`) and the pool’s `totalPayout` (`924.00`). This output proves the distributed payouts that result from the declared dividend. ([/tmp/mvp-random-settlement-01d03bca-940a-504b-afde-88f21457f31c.json])

## Computation & rounding references
- The rounding rules for the Zero MVP are codified in `docs/design/domain/rules/rounding-rules.md` and `docs/design/domain/rules/settlement-formulas.md`. Breakage is explicitly defined as the remainder left after applying the declared dividend to every winning unit in the pool. ([/home/magcyh/projects/zero-system/docs/design/domain/rules/rounding-rules.md], [/home/magcyh/projects/zero-system/docs/design/domain/rules/settlement-formulas.md])
- `scripts/run_settlement_vectors.py` performs the automated check. It recomputes breakage as `net - declared * units` and compares the values to the canonical vectors, ensuring that this math is reproducible across test runs. ([/home/magcyh/projects/zero-system/scripts/run_settlement_vectors.py])

## Commission & deductions
- The MVP randomized script explicitly passes `"commissionRate":0.0` in the pool creation request, so the pools in this proof capture **gross pool = net pool**. With no commission withheld, any remaining currency after rounding (breakage) is what settles to the house instead of being returned to bettors. This behavior keeps the math transparent for MVP demos while still exercising the same code paths that would apply deductions in production. ([/home/magcyh/projects/zero-system/scripts/run_mvp_randomized_scenario.sh])

## Evidence catalog
1. `/tmp/mvp-random-summary.json` – race metadata, bet count, runner count, and account count for the proof run.
2. `/tmp/settlement-vectors-result.json` – declared dividends/breakage captured after the final proof pass.
3. `/tmp/mvp-random-settlement-<poolId>.json` – actual settlement payloads for each pool; sample highlighted above for PFT.
4. `/tmp/mvp-random-bets.jsonl` & `/tmp/mvp-random-wallet-*.json` – raw bets and wallet debits used to validate traceability.

Together, these artifacts plus the canonical payout sheet document the bets, dividends, net pools, rounding math, and breakage that support the MVP showcase.
