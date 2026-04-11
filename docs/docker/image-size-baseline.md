# Image Size Baseline (IMG-OPT-001)

Date: 2026-04-11
Runtime template: `docker/Dockerfile.spring-boot-module`
Runtime base: `eclipse-temurin:21-jre-alpine`
Build command: `./scripts/build-boot-image.sh <module> zero/<module>:ms-v3-all`

## Baseline Snapshot

| Module | Image Tag | Size (bytes) | Size (MB, docker) |
|---|---|---:|---:|
| `dividend-service/dividend-boot` | `zero/dividend-boot:ms-v3-all` | 299780486 | 300 |
| `event-info-service/event-info-boot` | `zero/event-info-boot:ms-v3-all` | 301506919 | 302 |
| `event-service/event-boot` | `zero/event-boot:ms-v3-all` | 304443741 | 304 |
| `notification-service/notification-boot` | `zero/notification-boot:ms-v3-all` | 325725996 | 326 |
| `orchestrator-service/orchestrator-boot` | `zero/orchestrator-boot:ms-v3-all` | 304502524 | 305 |
| `pool-service/pool-boot` | `zero/pool-boot:ms-v3-all` | 311159563 | 311 |
| `settlement-service/settlement-boot` | `zero/settlement-boot:ms-v3-all` | 300590889 | 301 |
| `wagering-service/wagering-boot` | `zero/wagering-boot:ms-v3-all` | 315426450 | 315 |
| `wallet-service/wallet-boot` | `zero/wallet-boot:ms-v3-all` | 302116495 | 302 |

## Budget Policy (Initial)

Policy target: keep growth below approximately 8 percent from baseline while follow-up tuning continues.

| Image Repository | Budget (bytes) |
|---|---:|
| `zero/dividend-boot` | 324000000 |
| `zero/event-info-boot` | 326000000 |
| `zero/event-boot` | 329000000 |
| `zero/notification-boot` | 352000000 |
| `zero/orchestrator-boot` | 329000000 |
| `zero/pool-boot` | 336500000 |
| `zero/settlement-boot` | 325000000 |
| `zero/wagering-boot` | 341000000 |
| `zero/wallet-boot` | 327000000 |

## Verification Command

```bash
./scripts/check_image_size_budget.sh --mode warn --tag-suffix ms-v3-all
```

