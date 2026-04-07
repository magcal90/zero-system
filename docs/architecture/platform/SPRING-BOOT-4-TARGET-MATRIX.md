# Spring Boot 4 Target Compatibility Matrix

Status: provisional governance lock for uplift planning (SB4-UP-002).
This record started as target-state planning and is now aligned with the applied baseline.

## Target Version Set
| Area | Target Line | Notes |
|---|---|---|
| Spring Boot | `4.0.x` | Root parent now runs on `4.0.5`. |
| Spring Cloud | `2025.1.x` | Must be validated with chosen Boot 4 patch. |
| springdoc | `2.8.x` | Replace module-local `2.6.0` pins. |
| Spring gRPC | `0.11.x` | Keep aligned with Boot/Cloud matrix. |
| protobuf | `4.29.x` line | Centralize; remove `common-proto` drift. |
| grpc-java | `1.69.x` line | Centralize; remove `common-proto` drift. |
| Camel Spring Boot | `4.14.x` (validate) | Keep unless matrix validation requires patch uplift. |
| Testcontainers | `1.21.3` | Already BOM-managed; revalidate post-parent bump. |
| JUnit Jupiter | `5.11.x` line | Consolidate module-local drift to centralized governance. |

## Alignment Approach
1. Lock matrix in planning/governance first.
2. Normalize fragmented module-local pins.
3. Run parent bump only after prerequisite convergence.

## Unresolved Questions
1. Exact Boot 4 patch and Cloud 2025.1 patch pairing.
2. Final springdoc patch for mixed MVC/WebFlux modules.
3. Confirmed Spring gRPC patch-level compatibility.
4. Proto toolchain modernization details to remove `javax.annotation-api` risk.
