# SPRING-BOOT-4-COMPATIBILITY-MATRIX

## Purpose
Repository-local governance record for the Spring Boot 4 uplift target matrix.

This document is planning/governance only:
- no direct upgrade is executed here
- all version changes must be implemented in later uplift slices

## Locked Target Matrix (SB4-UP-002)
| Component | Current anchor(s) | Locked target set | Ownership | Status |
|---|---|---|---|---|
| Spring Boot parent | `3.5.6` at root parent | `4.0.0` (selected in SB4-UP-005) | root parent + uplift plan | locked patch |
| Spring Cloud | BOM `2025.0.0` | `2025.0.x` line aligned with Boot `4.0.x` | `platform/zero-platform-bom` | locked line |
| Spring gRPC | BOM `0.11.0` + module starter usage | keep `0.11.x` only if verified with selected Boot/Cloud matrix; otherwise update as one lock-step unit | `platform/zero-platform-bom` | provisional lock |
| springdoc | module-local `2.6.0` pins in 4 application modules | `2.8.x` line and move ownership to BOM/property governance | module pins -> BOM-governed | locked line |
| Protobuf / gRPC Java | root props (`protobuf 4.29.2`, `grpc 1.69.0`) vs `common-proto` (`protobuf 4.28.2`, `grpc 1.61.0`) | single unified repo baseline (exact versions set in SB4-UP-004) | root/BOM + `common-proto` | locked strategy |
| Camel Spring Boot starter | root `4.14.0` | keep major `4.x`; verify exact compatibility with Boot `4.0.x` before bump | root/BOM governance | provisional lock |
| Test stack | JUnit/Testcontainers partially split | keep Jupiter/Testcontainers in BOM-governed set; remove module-local test BOM drift | BOM + module cleanup | locked strategy |

## Locked-Together Dependency Set
The following must be validated and changed together during uplift execution:
1. Spring Boot parent line
2. Spring Cloud BOM line
3. Spring gRPC BOM line and starters
4. springdoc line and module-level pin cleanup
5. protobuf/grpc toolchain alignment in `common-proto`

## Unresolved Compatibility Questions
1. Exact Spring Cloud `2025.0.x` patch verified against chosen Boot patch.
2. Whether Spring gRPC `0.11.x` remains fully compatible with chosen Boot/Cloud patch pair.
3. Exact springdoc `2.8.x` patch to standardize and whether any WebFlux-specific adjustments are required in notification-service.
4. Whether Camel `4.14.0` should be retained or moved within 4.x for best Boot 4 compatibility.

## Prerequisites Before Parent Bump
1. Remove module-local springdoc pin drift and centralize target line.
2. Resolve `common-proto` version drift and legacy `javax.annotation-api` risk.
3. Reduce module-local dependencyManagement/version drift for test stack.
4. Keep matrix changes traceable in `docs/plans/SPRING-BOOT-4-UPLIFT-PLAN.md`.
