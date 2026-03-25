# Task 074: Failure Injection Pack v2

## Status
Completed.

## Goal
Add bounded fault drills for broker and connector transient disruptions.

## Scope
1. Add broker-hiccup and connector-pause scenarios.
2. Define deterministic recovery criteria and evidence outputs.
3. Keep scenarios safe for local demo runtime.

## Acceptance
1. Each new drill has explicit pass/fail criteria.
2. Recovery convergence is evidenced.
3. No persistent damage to local runtime state.

## Regression Gate
- `./scripts/run_runtime_chaos_pack.sh`
