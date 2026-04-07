# SPRING-BOOT-4-COMPATIBILITY-MATRIX

## Purpose
Repository-local governance record for the Spring Boot 4 uplift target matrix.

This document is planning/governance only:
- no direct upgrade is executed here
- all version changes must be implemented in later uplift slices

## Current Compatibility Matrix (SB4-UP + SB4-TU)
| Component | Current anchor(s) | Target set | Ownership | Status |
|---|---|---|---|---|
| Spring Boot parent | `4.0.5` at root parent | `4.0.x` | root parent + uplift plan | active |
| Spring Cloud | BOM `2025.1.1` | `2025.1.x` line aligned with Boot `4.0.x` | `platform/zero-platform-bom` | active |
| Spring gRPC | BOM `0.11.0` + module starter usage | keep `0.11.x` only if verified with selected Boot/Cloud matrix; otherwise update as one lock-step unit | `platform/zero-platform-bom` | provisional lock |
| springdoc | BOM-governed `3.0.1` | `3.0.x` line | BOM-governed | active |
| Jackson | root `dependencyManagement` imports `tools.jackson:jackson-bom:3.1.1` | keep `3.1.x` line repo-wide unless Boot compatibility requires lock-step update | root `pom.xml` | active |
| Protobuf / gRPC Java | root props (`protobuf 4.29.2`, `grpc 1.69.0`) | single unified repo baseline | root/BOM + `common-proto` | active (with javax hold) |
| Camel Spring Boot starter | root `4.14.0` | keep major `4.x`; verify compatibility in runtime proofs | root/BOM governance | provisional lock |
| Test stack | mixed module-local style, partially normalized in TU-002 and pool Testcontainers alignment follow-up | prefer Boot 4 starter-style in Spring modules | BOM + module cleanup | in-progress |

## Locked-Together Dependency Set
The following must be validated and changed together during uplift execution:
1. Spring Boot parent line
2. Spring Cloud BOM line
3. Spring gRPC BOM line and starters
4. springdoc line and module-level pin cleanup
5. protobuf/grpc toolchain alignment in `common-proto`

## Remaining Compatibility Questions
1. Whether Spring gRPC `0.11.x` remains fully compatible with long-run runtime/readiness load.
2. Whether Camel `4.14.0` should move within 4.x for best Boot 4 compatibility.
3. When gRPC/protoc generation can drop `javax.annotation-api` safely without toolchain break.

## Verification Baseline
1. `mvn -q -DskipTests compile`
2. `./scripts/run_mvp2_readiness_gate.sh --strict`
3. `./scripts/check_mvp2_readiness_summary_schema.sh /tmp/mvp2-readiness-summary.json`
4. `./scripts/check_mvp2_readiness_artifact_consistency.sh /tmp/mvp2-readiness-summary.json`
