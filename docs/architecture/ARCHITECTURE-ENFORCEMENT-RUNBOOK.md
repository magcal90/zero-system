# Architecture Enforcement Runbook

## Purpose

Fast troubleshooting map for `architecture-enforcement` failures in local runs and GitHub Actions.

Primary commands:

1. `make architecture-ci-parity`
2. `./scripts/run_architecture_enforcement_gate.sh`

## Failure Quick Map

### 1) `package ...application.port.output does not exist` (or stale `...port.out...` import)

Probable cause:
- Java source file located under ignored path segment `.../out/...` and not committed.

Fix:
1. Move package path/import from `port.out` to `port.output` (or another non-ignored segment).
2. Update imports across affected modules.
3. Commit the new source path.

Verify:
1. `./scripts/check_ignored_java_sources.sh`
2. `make architecture-ci-parity`

### 2) `google/type/money.proto: File not found` or protoc dependency-path errors

Probable cause:
- stale/corrupted proto unpack temp state in `common-proto/target`.

Fix:
1. Re-run gate (it resets `common-proto/target` pre-compile).
2. If persistent, manually clear and rerun:
- `rm -rf common-proto/target`
- `./scripts/run_architecture_enforcement_gate.sh`

Verify:
1. `make architecture-ci-parity`

### 3) `package org.junit.jupiter... does not exist` or `package org.mockito... does not exist`

Probable cause:
- module test classpath missing explicit test dependencies.

Fix:
1. Add required test deps in module `pom.xml` (for example `spring-boot-starter-test`, `junit-jupiter-api`, `mockito-core`, `mockito-junit-jupiter`, `assertj-core` as needed).
2. Re-run focused module test compile.

Verify:
1. `mvn -q -pl <module> -am -DskipTests test-compile`
2. `make architecture-ci-parity`

### 4) Constructor/signature mismatch after moving classes between modules

Probable cause:
- stale local compiled classes under module `target/` shadowing moved sources.

Fix:
1. Clean target dirs for affected modules (or run targeted `clean compile`).
2. Re-run module compile and gate.

Verify:
1. `mvn -q -pl <affected-service> -am -DskipTests compile`
2. `./scripts/run_architecture_enforcement_gate.sh`

## CI/Local Parity Rule

Before pushing architecture-related changes, run in this order:

1. `make architecture-preflight`
2. `make architecture-enforcement`

Use `make architecture-ci-parity` to run both in one command.
