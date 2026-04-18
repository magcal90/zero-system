# Task ARC-COMP-001: Placeholder Service Scope Cleanup

## Status
Completed.

## Goal
Decide and enforce strategy for scaffold-only services so active score scope reflects delivered system capabilities.

## Scope
- Assess current role of `sale-terminal-service` and `online-sale-service` in build/CI/runtime paths.
- Choose one path per module: remove from active scope, defer with explicit exclusion, or implement minimal vertical slice.
- Align Maven reactor/CI routing/docs with chosen strategy (no hidden active placeholders).

## Decision
- `sale-terminal-service`: deferred from active architecture/verification scope until it has real layered implementation.
- `online-sale-service`: kept in active verification scope as the next customer-web implementation target.

## Changes Applied
- CI path routing and local parity scripts no longer treat `sale-terminal-service` as part of active module verification.
- Architecture-enforcement gate root module set now excludes `sale-terminal-service`.
- Service overview and architecture-exception docs now explicitly capture defer-vs-active status.

## Acceptance Criteria
- No scaffold-only service remains unintentionally in active quality/completeness scope.
- Decision is documented and traceable in repo tasks/docs.
- Architecture and static-analysis gates remain green.

## Verification
- `./scripts/run_architecture_enforcement_gate.sh`
- `mvn -q -Dmaven.repo.local=/tmp/zero-system-m2 -Pstatic-analysis -DskipTests -Dzero.static.analysis.failOnViolation=true verify`
