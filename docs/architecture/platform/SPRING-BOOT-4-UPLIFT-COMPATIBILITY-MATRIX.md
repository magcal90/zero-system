# Spring Boot 4 Uplift Compatibility Matrix (SB4-UP-002)

Purpose:
- capture the locked target version set for the new Boot 4 uplift program before the root parent bump.

Scope:
- governance/planning only
- no actual dependency or parent upgrade in this record

## Locked Target Set (Version Lines)
- Spring Boot parent: `4.0.x`
- Spring Cloud: `2025.0.x`
- springdoc OpenAPI starter: `2.8.x`
- Spring gRPC: `0.11.x`
- Protobuf/gRPC toolchain: repo-wide aligned set (remove `common-proto` drift)
- Camel Spring Boot starter: `4.14.x` with explicit compatibility validation gate
- Test baseline: JUnit Jupiter `5.11.x`, Testcontainers `1.21.x`, Surefire `3.5.4`

## Historical High-Risk Drift (Resolved in SB4-UP/SB4-TU)
- Root parent was `3.5.6` before uplift; it is now `4.0.5`.
- springdoc `2.6.0` per-module pins were removed and centralized in BOM.
- `common-proto` protobuf/grpc drift was normalized; compatibility follow-ups continue under TU slices.

## Unresolved Questions (Before Parent Bump)
1. Exact patch selection for Boot `4.0.x` and Cloud `2025.0.x` pair.
2. Exact springdoc `2.8.x` patch.
3. Spring gRPC confirmation for selected Boot/Cloud patch pair.
4. Camel `4.14.x` sufficiency under selected Boot 4 patch.

## Execution Link
- Canonical uplift execution plan: `docs/plans/SPRING-BOOT-4-UPLIFT-PLAN.md`
