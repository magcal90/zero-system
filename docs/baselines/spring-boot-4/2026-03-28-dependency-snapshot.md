# Dependency and Platform Snapshot (SB4-001)
Date: 2026-03-28

## Scope
Read-only baseline of current dependency/version structure and platform-related migration risks.

## Root Dependency Structure
- Root is parented directly to `spring-boot-starter-parent:3.5.6`.
- Root defines a broad inherited `<dependencies>` block (web/security/batch/cloud/kafka/grpc/etc).
- Root `dependencyManagement` imports:
  - `spring-cloud-dependencies`
  - `spring-grpc-dependencies`
  - `testcontainers-bom`
- No internal `platform/zero-platform-bom` module exists yet.

## Version Governance Snapshot
Observed signs of version fragmentation:
- Local `dependencyManagement` blocks repeated in child modules (for example JUnit BOM imports in multiple modules).
- Multiple surefire plugin versions in use across repository.
- `springdoc-openapi-starter-webmvc-ui` pinned per module (not centralized).
- `common-proto` has protobuf/gRPC version overrides that differ from root properties.

## Starter Usage Pattern
- Spring Boot starters are used directly across many modules.
- `spring-kafka` and `spring-kafka-test` are referenced directly in module poms.
- Current services remain organized around `*-application`, `*-domain`, `*-dataaccess`, `*-messaging`; no `*-boot` modules yet.
- No `platform/*` starter modules are present.

## Baseline Risks for SB4 Migration
- High: Missing internal platform BOM/starter foundation increases upgrade blast radius.
- High: Root-level inherited dependency block can create broad implicit coupling.
- Medium-High: Version and plugin sprawl increase dependency mediation risk.
- Medium-High: Spring framework dependencies appear in application-service modules, which can blur layering boundaries.
- Medium: Mixed test stack/tooling versions may destabilize migration verification.

## Failure Attribution
- Pre-existing failures/issues observed during this snapshot: none (read-only analysis).
- Issues caused by SB4-001 work: none.
