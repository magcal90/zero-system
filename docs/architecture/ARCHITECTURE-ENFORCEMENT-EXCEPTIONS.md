# Architecture Enforcement Exceptions

## Scope

This file tracks temporary enforcement exceptions and deferred hardening items for the architecture-enforcement rollout.

## Active CI Gate

- Workflow: `.github/workflows/architecture-enforcement-ci.yml`
- Script: `scripts/run_architecture_enforcement_gate.sh`
- Local command: `make architecture-enforcement`
- Runbook: `docs/architecture/ARCHITECTURE-ENFORCEMENT-RUNBOOK.md`

## Temporary Exceptions

- None.

## Week 1 Baseline Audit - 2026-04-25

- Owner: SAA
- Review trigger: any new module family, service boundary change, or architecture gate failure.
- Result: no active temporary architecture-enforcement exceptions.
- Deferred item: `sale-terminal-service` remains outside active enforcement until the flat-service activation trigger below is met.
- Verification path: `./scripts/run_architecture_enforcement_gate.sh`

## Resolved In Phase4-Slice-02

1. `wagering-api` now wires `zero-ban-adapters-in-api`.
- Resolution: integration tests that needed adapter modules were moved to `wagering-boot` test scope.

2. `settlement-api` now wires `zero-ban-adapters-in-api`.
- Resolution: query orchestration and query DTOs moved to `settlement-usecase`; API layer now depends on query ports rather than persistence adapter types.

## Resolved In Phase4-Slice-03

1. Scope-aware guard for test-library leakage in production scope is now active in the architecture gate.
- Resolution: `scripts/check_test_lib_scope.py` validates direct dependencies in covered families and fails when test libraries are declared outside `<scope>test</scope>`.
- Resolution: obsolete root Enforcer execution `zero-ban-test-libs-in-main-modules` has been removed to avoid conflicting/unused governance paths.

## Resolved In Phase4-Slice-04

1. ArchUnit coverage is expanded from pool/wagering-only to all layered enforced families.
- Resolution: architecture package maps and import scope now include wallet/event/event-info/settlement/dividend/orchestrator/notification.
- Resolution: controller package rule generalized to `com.zero..application..` to support `application.api` and `application.web` delivery styles consistently.

## Resolved In Phase4-Slice-05

1. Cross-service adapter isolation checks extended beyond pool/wagering baseline.
- Resolution: `CrossServiceAdapterIsolationTest` now includes wallet adapter isolation assertions against pool/wagering adapters and reciprocal checks.

## Resolved In Phase4-Slice-06

1. Cross-service adapter isolation checks expanded to event/event-info adapters.
- Resolution: `CrossServiceAdapterIsolationTest` now asserts event adapters do not depend on event-info adapters and vice versa.
- Resolution: `tests/unit-tests` includes event/event-info adapter modules on test classpath to ensure rules run against concrete classes.

## Resolved In Phase4-Slice-07

1. Cross-service adapter isolation checks expanded to settlement/dividend adapters.
- Resolution: `CrossServiceAdapterIsolationTest` now asserts settlement adapters do not depend on dividend adapters and vice versa.
- Resolution: `tests/unit-tests` includes settlement/dividend adapter modules on test classpath to ensure rules run against concrete classes.

## Resolved In Phase4-Slice-08

1. Cross-service adapter isolation checks expanded to orchestrator/notification adapters.
- Resolution: `CrossServiceAdapterIsolationTest` now asserts orchestrator adapters do not depend on notification adapters and vice versa.
- Resolution: `tests/unit-tests` includes orchestrator/notification adapter modules on test classpath to ensure rules run against concrete classes.

## Resolved In Phase4-Slice-09

1. Cross-service adapter isolation moved from pair-by-pair checks to full matrix enforcement.
- Resolution: `CrossServiceAdapterIsolationTest` now enforces adapter isolation across all covered service families in a single exhaustive rule loop.

## Resolved In Phase4-Slice-10

1. Added guard against local-only ignored Java sources causing CI/local drift.
- Resolution: architecture gate now runs `scripts/check_ignored_java_sources.sh` before compile/test steps.
- Resolution: CI workflow paths include the new script so updates to this guard are always validated.

## Resolved In Phase4-Slice-11

1. Added closeout-level contributor guidance to prevent recurring `out/` package drift.
- Resolution: `AGENTS.md` now explicitly bans Java package paths under `.../out/...`.
- Resolution: `Makefile` now includes `arch-ignored-java-check` helper for targeted local validation.

## Resolved In Phase4-Slice-12

1. Hardened architecture-enforcement CI determinism.
- Resolution: `run_architecture_enforcement_gate.sh` now uses one shared isolated Maven local repo for both compile and ArchUnit stages.
- Resolution: Maven runs in batch/no-transfer-progress mode (`-B -ntp`) for stable CI behavior and logs.

## Resolved In Phase4-Slice-13

1. Stabilized common-proto unpack behavior to reduce intermittent protoc dependency path failures.
- Resolution: architecture gate now clears `common-proto/target/protoc-dependencies` and `common-proto/target/dependency-maven-plugin-markers` before compile stage.

## Resolved In Phase4-Slice-14

1. Added unified preflight wrapper and CI parity helper command.
- Resolution: `scripts/run_architecture_preflight.sh` runs ignored-source check, test-lib-scope check, then full architecture gate.
- Resolution: `Makefile` includes `architecture-ci-parity` target to run preflight + gate exactly as local release checklist.

## Resolved In Phase4-Slice-15

1. Added architecture-enforcement troubleshooting runbook.
- Resolution: `docs/architecture/ARCHITECTURE-ENFORCEMENT-RUNBOOK.md` maps common failure signatures to fast fixes and verification commands.

## Resolved In Phase4-Slice-22

1. Completed legacy `port.out` source cleanup for active service code.
- Resolution: no Java source files remain under `src/main|test/java/**/port/out/**`.
- Resolution: active service code uses `port.output` naming convention to avoid `.gitignore` `out/` collisions.

## Resolved In ARC-COMP-001

1. Flat-service scope cleanup for `sale-terminal-service` and `online-sale-service`.
- Finding: both services were placeholder-only shells.
- Decision:
  - `sale-terminal-service`: explicitly deferred from active architecture-enforcement scope.
  - `online-sale-service`: kept in active verification scope as the next implementation target, now onboarded with layered modules.
- Resolution: architecture-enforcement/module-verification/local parity scripts now exclude `sale-terminal-service` from active gate root sets.

## Fully Enforced Families

- `pool-*`
- `wagering-*`
- `wallet-*`
- `event-*`
- `event-info-*`
- `settlement-*`
- `dividend-*`
- `orchestrator-*`
- `notification-*`
- `online-sale-*`

## Next Hardening Step

1. Add package-level ArchUnit coverage for `sale-terminal-service` once it moves beyond placeholder packages and exposes stable layering boundaries.
2. Keep architecture gate as release-blocking CI and monitor for newly introduced module families that must be added to the adapter isolation matrix.

## Flat-Service Activation Trigger

`sale-terminal-service` currently has placeholder-only structure. Use the following policy:
- `sale-terminal-service`: deferred; do not onboard until explicit activation decision.

Activate architecture-enforcement onboarding when all conditions below are true:

1. Source packages include at least two distinct layered concerns (for example API + persistence-adapter, or API + messaging-adapter).
2. Module graph introduces service-specific adapter artifacts or equivalent package boundaries.
3. Service has a stable runtime composition pattern (either explicit `*-boot` module or documented flat-runtime exception).

When triggered, execute this onboarding checklist in one slice:

1. Add the service package roots to `tests/unit-tests/src/test/java/com/zero/architecture/BaseArchitectureTest.java`.
2. Extend package constants/arrays in `tests/unit-tests/src/test/java/com/zero/architecture/ArchitecturePackages.java`.
3. Wire minimal Enforcer executions in the service POMs matching the selected structure.
4. Add cross-service adapter isolation entries to `CrossServiceAdapterIsolationTest` if adapters exist.
5. Run:
   - `./scripts/run_architecture_enforcement_gate.sh`
   - targeted `mvn -q -pl <service-module> -am -DskipTests test-compile`

## CI Parity Checklist

Run this sequence before pushing architecture-enforcement changes:

1. `make architecture-preflight`
2. `make architecture-enforcement`

Expected pass signals:

1. `[arch-gate] ignored-java-source check PASS`
2. `[arch-gate] test-lib-scope check PASS`
3. `[arch-gate] PASS`

Common failure signatures and first checks:

1. `package ...application.port.output does not exist` (or stale `...port.out...` import):
- Cause: source file likely under ignored `.../out/...` path or mixed old/new imports.
- Fix: use `port.output` consistently and update all imports/usages.

2. `google/type/money.proto: File not found` during `common-proto` compile:
- Cause: stale proto unpack/cache marker state.
- Fix: gate now resets `common-proto/target` before compile to avoid stale unpack/temp state; if still failing, inspect local filesystem permissions for `common-proto/target`.

## Runtime Budget (Warn-Only)

Architecture gate emits warn-only runtime budget signals using environment variables:

1. `ARCH_GATE_WARN_TOTAL_SEC` (default `120`)
2. `ARCH_GATE_WARN_ARCHUNIT_SEC` (default `60`)

Behavior:

1. If threshold is exceeded, script prints `[arch-gate][warn] ...`.
2. Build result remains pass/fail based on core checks only (no budget hard-fail yet).
