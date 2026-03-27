# Architecture Guardrails Snapshot (SB4-001)
Date: 2026-03-28

## Scope
Snapshot of current enforcement for Clean/Hexagonal/DDD boundaries:
- ArchUnit and Spring Modulith tests
- Maven Enforcer boundaries
- Scripted governance checks and CI hooks

## ArchUnit and Modulith Guardrails
Present in `tests/unit-tests`:
- ArchUnit dependency and layer rules in:
  - `DomainInfraBoundaryArchTest`
  - `InfrastructureBoundaryArchTest`
- Spring Modulith structure verification in:
  - `CommonModuleStructureTest`

Current strengths:
- Domain package must not depend on infrastructure or Spring framework packages.
- Infrastructure package must not depend on business service packages.
- Messaging and dataaccess boundary rules are present.

Current coverage limits:
- Modulith verification currently targets `com.zero.common.domain.shared` only.
- Some ArchUnit package lists are hardcoded and may require updates as new contexts/packages are added.

## Maven Enforcer Boundary Rules
Present and active in:
- `common/pom.xml`
  - `ban-infrastructure-and-service-dependencies-in-common`
- `infrastructure/pom.xml`
  - `ban-service-dependencies-in-infrastructure`

Coverage limits:
- No root-wide Enforcer policy for dependency convergence/upper bounds/duplicate-class bans.

## Scripted Governance Checks
Baseline-relevant checks present:
- `tools/verify-docs.sh`
- `scripts/check_contract_drift_guard.sh`
- `scripts/check_event_contract_compatibility.py`
- `scripts/check_event_catalog_idempotency.sh`
- `scripts/validate_partition_key_policy.py`
- `scripts/check_identity_policy_drift.sh`

## Commands Run During Snapshot
Primary SB4-001 command (from plan):
- `mvn -q -pl tests/unit-tests -am test` -> PASS

Additional architecture/governance diagnostics executed:
- `./tools/verify-docs.sh` -> PASS
- `mvn -pl tests/contract-tests test` -> PASS (32 tests)
- `./scripts/check_event_catalog_idempotency.sh` -> PASS
- `python3 scripts/validate_partition_key_policy.py` -> PASS
- `./scripts/check_identity_policy_drift.sh --strict` -> PASS
- `python3 scripts/check_event_contract_compatibility.py --base-ref HEAD~1` -> PASS
- `./scripts/check_contract_drift_guard.sh HEAD~1` -> PASS
- `mvn -pl tests/unit-tests -am -Dtest='com.zero.tests.unit.architecture.*' test` -> FAIL (reactor no-matching-tests behavior)
- `mvn -pl tests/unit-tests -Dtest='com.zero.tests.unit.architecture.*' test` -> FAIL (missing local snapshot deps without `-am`)

## Failure Attribution
Pre-existing failures/issues:
- None on the SB4-001 required unit-test command.
- Two targeted diagnostic command failures were invocation/dependency-shape related, not product regressions.

Issues caused by SB4-001 work:
- none

## Baseline Risk Notes
- Architecture guardrails exist and are meaningful, but are distributed across unit-tests, enforcer rules, contract tests, and scripts.
- No explicit dedicated CI workflow was identified that runs architecture tests as a standalone mandatory gate for all changes.
