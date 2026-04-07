# Spring Boot Buildpack Images

## Scope
This repository builds OCI images via Spring Boot buildpacks only for executable service modules:

- `wagering-service/wagering-boot`
- `pool-service/pool-boot`
- `dividend-service/dividend-boot`
- `settlement-service/settlement-boot`
- `wallet-service/wallet-boot`
- `event-service/event-boot`
- `event-info-service/event-info-boot`
- `orchestrator-service/orchestrator-boot`
- `notification-service/notification-boot`

Non-executable modules (`*-domain-core`, `*-usecase`, `*-api`, `*-persistence-adapter`, `*-messaging-adapter`, `platform/*`, `common/*`, `common-proto`, `infrastructure/*`, `tests/*`) must not build OCI images.

## Why Buildpacks Here
- Consistent image construction across services.
- Layer-aware Spring Boot packaging by default.
- Less Dockerfile duplication for standard Java service containers.

## Image Naming Convention
Images use:

- `zero/<artifactId>:<version>`

Configured centrally in root `pom.xml` via `zero.image.name.prefix` and the Spring Boot Maven plugin image name template.

## Local Commands
Build one service image:

```bash
./scripts/build_service_images.sh --module wallet-service/wallet-boot --skip-tests
```

Build all service images:

```bash
./scripts/build_service_images.sh --all --skip-tests
```

Direct Maven command for one module:

```bash
mvn -pl wallet-service/wallet-boot -am -DskipTests spring-boot:build-image-no-fork
```

## Layering Notes
- Spring Boot jar layering is enabled in root plugin configuration.
- No custom layer rules are defined; default Spring Boot layering is used to keep configuration minimal and predictable.

## Dockerfile Coexistence
`docker/Dockerfile.service` is still retained for current compose/runtime flows and rollback safety.

Current policy:
- Prefer buildpacks for standard service image creation.
- Keep Dockerfiles where runtime scripts/flows still rely on them.
- Remove Dockerfile paths only after runtime/CI flow parity is proven.

## CI Integration
- Manual workflow: `.github/workflows/service-image-build.yml` (**Service Image Build**).
- The workflow builds images only for the executable module allowlist above.
- PR guardrail/module verification paths remain unchanged (no mandatory image build in default PR checks).
