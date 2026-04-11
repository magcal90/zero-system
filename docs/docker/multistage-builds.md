# Spring Boot Multi-Stage Image Builds

## Goal
Build any Spring Boot `*-boot` module with one reusable Dockerfile template from repo root.

## Files
- Docker template: `docker/Dockerfile.spring-boot-module`
- jlink pilot template: `docker/Dockerfile.spring-boot-module.jlink`
- Build helper: `scripts/build-boot-image.sh`

## Template Behavior
- Accepts build arg: `BOOT_MODULE=<path-to-boot-module>`
- Builds module from repo root with:
  - `mvn -U -ntp -pl <module> -am -DskipTests package`
- Selects the single runnable Spring Boot jar from `<module>/target`
- Final runtime image:
  - JRE-only (no Maven toolchain), based on `eclipse-temurin:21-jre-alpine`
  - copies only `application.jar` from builder stage
  - non-root user
  - `ENTRYPOINT ["java", "-jar", "application.jar"]`

## Build Any Boot Module

```bash
./scripts/build-boot-image.sh [--runtime standard|jlink] <boot-module-path> [image-tag]
```

The helper script fails fast for non-`*-boot` paths to avoid accidental image builds for library modules.

Examples:

```bash
./scripts/build-boot-image.sh wagering-service/wagering-boot zero/wagering-service:latest
./scripts/build-boot-image.sh wallet-service/wallet-boot zero/wallet-service:latest
./scripts/build-boot-image.sh --runtime jlink wallet-service/wallet-boot zero-system-wallet-service:latest
```

Equivalent direct Docker command:

```bash
DOCKER_BUILDKIT=1 docker build \
  -f docker/Dockerfile.spring-boot-module \
  --build-arg BOOT_MODULE=wagering-service/wagering-boot \
  -t zero/wagering-service:latest \
  .
```

## Verification Commands

```bash
docker image inspect zero/wagering-service:latest --format '{{.Id}} {{.Size}}'
docker history --no-trunc zero/wagering-service:latest
docker run --rm --entrypoint sh zero/wagering-service:latest -lc 'id && command -v mvn || true'
```

## Size Governance

- Baseline and budgets: `docs/docker/image-size-baseline.md`
- Audit notes: `docs/docker/dependency-footprint-audit.md`
- Budget checker:

```bash
./scripts/check_image_size_budget.sh --mode warn --tag-suffix ms-v3-all
```

## Notes
- Build context is repo root; keep `.dockerignore` current to avoid slow context uploads.
- If a module fails to build, verify it is a real executable `*-boot` module with a runnable Spring Boot jar.
- `--runtime jlink` is an optimization pilot path; default `standard` remains the stable baseline.
