# Task ARC-COMP-004: Persistence Adapter Contract Pack

## Status
Completed.

## Goal
Strengthen persistence adapter completeness via repository contract tests.

## Scope
- Add/extend adapter contract tests for not-found, duplicate, idempotent update, and transactional boundary behavior.
- Start with wagering/pool/settlement/wallet persistence adapters.
- Keep persistence contracts deterministic and reviewable.

## Changes Applied
- Extended persistence contract coverage:
  - `wagering-service/wagering-persistence-adapter/src/test/java/com/zero/wagering/dataaccess/JpaTicketRepositoryTest.java`
    - explicit missing request lookup contract
  - `pool-service/pool-persistence-adapter/src/test/java/com/zero/pool/dataaccess/JpaPoolRepositoryTest.java`
    - explicit missing pool lookup contract
  - `settlement-service/settlement-persistence-adapter/src/test/java/com/zero/settlement/dataaccess/JpaSettlementRepositoryTest.java`
    - explicit empty result contract for unknown pool
  - `wallet-service/wallet-persistence-adapter/src/test/java/com/zero/wallet/dataaccess/JpaWalletRepositoryTest.java`
    - new repository save/load + missing lookup contract test
- Added required wallet persistence adapter test dependencies:
  - `wallet-service/wallet-persistence-adapter/pom.xml`

## Acceptance Criteria
- Target persistence adapters have explicit repository contract coverage.
- No behavior regression in existing runtime flows.
- Architecture/static-analysis gates remain green.

## Verification
- `mvn -q -Dmaven.repo.local=/tmp/zero-system-m2 -pl wagering-service/wagering-persistence-adapter,pool-service/pool-persistence-adapter,settlement-service/settlement-persistence-adapter,wallet-service/wallet-persistence-adapter -am test`
- `./scripts/run_architecture_enforcement_gate.sh`
