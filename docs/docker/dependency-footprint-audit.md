# Dependency Footprint Audit (IMG-OPT-002)

Date: 2026-04-11
Source: `application.jar` contents from `ms-v3-all` images

## Quick Metrics by Service

| Image | BOOT-INF libs | jackson 2.x jars | jackson 3.x jars | spring-cloud jars | opentelemetry jars |
|---|---:|---:|---:|---:|---:|
| `zero/dividend-boot` | 156 | 3 | 3 | 2 | 15 |
| `zero/event-info-boot` | 160 | 5 | 2 | 2 | 15 |
| `zero/event-boot` | 170 | 5 | 3 | 2 | 15 |
| `zero/notification-boot` | 205 | 5 | 3 | 2 | 15 |
| `zero/orchestrator-boot` | 170 | 5 | 3 | 2 | 15 |
| `zero/pool-boot` | 178 | 3 | 3 | 2 | 15 |
| `zero/settlement-boot` | 158 | 3 | 3 | 2 | 15 |
| `zero/wagering-boot` | 189 | 3 | 3 | 2 | 15 |
| `zero/wallet-boot` | 165 | 3 | 3 | 2 | 15 |

## Findings

1. Mixed Jackson major versions are present in all boot modules (`2.x` and `3.x`), indicating transitional overlap.
2. Every service carries the same OTel baseline (~15 jars), suggesting a shared starter footprint.
3. Notification and wagering have the highest jar count and are good targets for the first pruning pass.

## Low-Risk Follow-up Candidates

1. Validate whether Jackson 2 transitional artifacts are still required in each service path.
2. Confirm whether all services require the full OTel exporter set in default runtime profile.
3. Review Spring Cloud dependency necessity in services that do not consume cloud client features at runtime.

## Recommended Next Slice

`IMG-OPT-007` should run a bounded `jlink` pilot (`wallet-boot` first) and compare size/startup/runtime diagnostics against the current Temurin Alpine baseline.
