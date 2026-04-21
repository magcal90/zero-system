# Task ARC-COMP-002: Cross-Service Usecase/Domain Dependency Cleanup

## Status
Completed.

## Goal
Remove compile-time cross-service leakage from `*-usecase` and `*-domain-core` modules.

## Scope
- Identify current direct cross-service dependencies in usecase/domain modules (starting with wagering-related paths).
- Replace direct dependencies with local ports/contracts where feasible.
- Keep behavior unchanged while tightening boundaries.

## Changes Applied
- Removed `wallet-usecase` test dependency from `wagering-usecase`:
  - `wagering-service/wagering-domain/wagering-usecase/pom.xml`
- Refactored wallet-failure saga integration test to use local failure envelopes (no cross-service wallet imports):
  - `wagering-service/wagering-domain/wagering-usecase/src/test/java/com/zero/wagering/domain/application/service/PlaceBetSagaWalletFailureIntegrationTest.java`

## Acceptance Criteria
- No direct cross-service dependencies remain in `*-usecase` or `*-domain-core` for targeted modules.
- ArchUnit/Enforcer continue to pass without relaxed rules.
- No runtime regression in core flows.

## Verification
- `./scripts/run_architecture_enforcement_gate.sh`
- `mvn -q -Dmaven.repo.local=/tmp/zero-system-m2 -pl wagering-service -am test-compile -DskipITs -DskipIntegrationTests`
