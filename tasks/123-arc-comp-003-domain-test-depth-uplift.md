# Task ARC-COMP-003: Domain Test Depth Uplift (Core Services)

## Status
Completed.

## Goal
Increase domain-level confidence with deeper invariant and edge-case tests.

## Scope
- Target core domain modules: wagering, wallet, pool, settlement domain-core.
- Add tests for invariants, state transitions, and numeric/business-rule edge cases.
- Map key tests to documented domain rules where possible.

## Changes Applied
- Added new wallet domain-core invariant tests:
  - `wallet-service/wallet-domain/wallet-domain-core/src/test/java/com/zero/wallet/domain/core/WalletTest.java`
    - duplicate reference rejection
    - 2-decimal balance precision guarantee
- Enabled domain-core test toolchain for wallet domain-core:
  - `wallet-service/wallet-domain/wallet-domain-core/pom.xml`

## Acceptance Criteria
- Meaningful increase in domain test depth for targeted modules.
- Rules/invariants are explicitly covered by tests.
- All quality gates remain green.

## Verification
- `mvn -q -Dmaven.repo.local=/tmp/zero-system-m2 -pl wagering-service/wagering-domain/wagering-domain-core,wallet-service/wallet-domain/wallet-domain-core,pool-service/pool-domain/pool-domain-core,settlement-service/settlement-domain/settlement-domain-core -am test`
- `./scripts/run_architecture_enforcement_gate.sh`
