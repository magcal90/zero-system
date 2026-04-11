# Image Optimization Slices

## Status

- `IMG-OPT-001` Baseline and budget: completed
- `IMG-OPT-002` Dependency footprint audit: completed
- `IMG-OPT-003` `.dockerignore` tightening: deferred (current context already under 1MB)
- `IMG-OPT-004` CI warn-only size check: completed
- `IMG-OPT-005` CI enforcing size check: completed via workflow `mode=strict`
- `IMG-OPT-006` low-risk dependency pruning: completed
- `IMG-OPT-007` jlink pilot: completed
- `IMG-OPT-008` rollout decision: completed

## Current Recommended Next Slice

- Optional follow-up: run `jlink` pilot for one additional service (`wagering-boot`) before considering default rollout.

## IMG-OPT-006 Outcome

- Fixed runtime-classpath pollution by changing `infrastructure/outbox-framework` dependency `com.zero:zero-test-starter` from default scope to `test`.
- Added explicit test-only dependency in `wagering-service/wagering-messaging-adapter`:
  - `com.zero:zero-test-starter` with `<scope>test</scope>`.
- Verification:
  - `mvn -q -Dmaven.repo.local=/tmp/zero-system-m2 -pl infrastructure/outbox-framework,wagering-service/wagering-messaging-adapter -am -DskipTests compile` passed.
  - `./scripts/build-boot-image.sh wallet-service/wallet-boot zero/wallet-service:ms-v1` passed.
  - `./scripts/build-boot-image.sh wagering-service/wagering-boot zero/wagering-service:ms-v1` passed.
- Resulting representative image sizes:
  - `zero/wallet-service:ms-v1` -> `299MB`
  - `zero/wagering-service:ms-v1` -> `313MB`

## IMG-OPT-007 Outcome

- Added opt-in `jlink` pilot path:
  - template: `docker/Dockerfile.spring-boot-module.jlink`
  - script flag: `./scripts/build-boot-image.sh --runtime jlink ...`
- Verification:
  - `./scripts/build-boot-image.sh --runtime jlink wallet-service/wallet-boot zero-system-wallet-service:latest` passed.
  - `docker run --rm --entrypoint sh zero-system-wallet-service:latest -lc 'id; command -v java; java -version'` passed.
  - `docker run --rm --name wallet-jlink-smoke -e SPRING_MAIN_WEB-APPLICATION-TYPE=none zero-system-wallet-service:latest` reached Spring startup and failed later on expected missing DB configuration (same category as baseline runtime smoke without infra).
- Size comparison (wallet):
  - baseline `zero/wallet-service:ms-v1` -> `299MB`
  - jlink pilot `zero-system-wallet-service:latest` -> `164MB`

## IMG-OPT-008 Decision

- Decision: keep `jlink` runtime as **opt-in only** for now.
- Rationale:
  - Default `standard` flow is already stable across all boot services.
  - `jlink` module set tuning required one corrective pass; broader rollout should follow additional service-level runtime verification.
  - This preserves low operational risk while allowing targeted adoption for environments where image size is critical.
