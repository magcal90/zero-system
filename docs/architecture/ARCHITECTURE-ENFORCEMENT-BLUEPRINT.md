# ARCHITECTURE-ENFORCEMENT-BLUEPRINT.md

## 1. Objective

This blueprint defines how the Zero Project enforces architectural boundaries across the repository using:

- module-level dependency guards with Maven Enforcer
- package/class-level boundary guards with ArchUnit
- targeted refactoring to sharpen layer responsibilities where current modules are mixed

The purpose is to preserve and progressively strengthen the intended Clean Architecture / Hexagonal / DDD design of the repo.

This blueprint is executable in slices. It is intended to guide both human contributors and AI coding agents.

---

## 2. Problem Statement

The repository currently shows signs of architectural drift:

- platform starters are broad and may leak inward
- some modules rely on transitive dependencies rather than declaring direct ones
- `*-application` and `*-application-service` may both contain orchestration logic
- adapter modules may risk coupling sideways across services
- some modules may include test libraries in production scope
- module names imply a layered design, but responsibility boundaries are not always sharp

This blueprint defines the target layering, enforcement rules, rollout strategy, and acceptance criteria.

---

## 3. Target Architectural Model

The repo follows this intended layering model.

### 3.1 Layers

#### A. Domain Core
Examples:
- `common-domain`
- `wagering-domain-core`
- `wallet-domain-core`
- `pool-domain-core`
- `dividend-domain-core`
- `settlement-domain-core`
- `event-domain-core`
- `event-info-domain-core`
- `orchestrator-domain-core`
- `notification-domain-core`

Responsibility:
- business entities
- value objects
- domain services
- domain policies
- domain events
- pure business rules

This layer must stay framework-light and infrastructure-independent.

---

#### B. Application Service
Examples:
- `common-application`
- `wagering-application-service`
- `wallet-application-service`
- `pool-application-service`
- `dividend-application-service`
- `settlement-application-service`
- `event-application-service`
- `event-info-application-service`
- `orchestrator-application-service`
- `notification-application-service`

Responsibility:
- use-case orchestration
- command/query handling
- coordination of domain objects
- definition/use of outbound ports
- business-level validation and flow

This layer owns what the use case does.

---

#### C. Delivery / Application Adapter
Examples:
- `wagering-application`
- `wallet-application`
- `pool-application`
- `dividend-application`
- `settlement-application`
- `event-application`
- `event-info-application`
- `orchestrator-application`
- `notification-application`

Responsibility:
- controllers
- request/response DTO mapping
- exception translation
- endpoint-level security
- OpenAPI-facing adapter code
- delivery-specific Spring configuration

This layer owns how requests enter and responses leave.

This layer must not contain use-case orchestration logic after cleanup.

---

#### D. Infrastructure Adapters
Examples:
- `*-dataaccess`
- `*-messaging`

Responsibility:
- persistence adapters
- repositories
- messaging publishers/consumers
- infrastructure-specific translation
- adapter implementations of outbound ports

These layers may depend inward on application/domain layers, but must not create sideways compile-time coupling to other services’ adapters.

---

#### E. Boot / Composition Root
Examples:
- `*-boot`

Responsibility:
- service startup
- bean composition
- runtime configuration
- autoconfiguration wiring
- assembly of adapters to ports

This is the main layer allowed to depend on platform starters.

---

#### F. Platform / Shared Runtime
Examples:
- `zero-spring-boot-starter`
- `zero-web-starter`
- `zero-kafka-starter`
- `zero-observability-starter`
- `zero-test-starter`

Responsibility:
- platform-level dependency curation
- runtime bundles
- shared infra conventions

These are outer-edge modules, not inner-layer dependencies.

---

## 4. Core Architectural Rules

### 4.1 Domain Core Rules

`*-domain-core` and `common-domain` must not depend on:

- Spring Boot starters
- platform starter modules
- Spring Cloud
- Spring Kafka
- Apache Kafka
- JPA / Hibernate persistence APIs
- `*-dataaccess`
- `*-messaging`
- `*-application`
- `*-boot`

Allowed dependencies:
- Java standard library
- domain-safe shared modules
- minimal utility libraries approved for domain use
- domain-level abstractions only

---

### 4.2 Application Service Rules

`*-application-service` and `common-application` must not depend on:

- `*-dataaccess`
- `*-messaging`
- `*-boot`
- broad platform starter modules

Allowed dependencies:
- own domain core
- shared common modules
- narrow framework abstractions only when justified
- ports/interfaces for outbound adapter interaction

Application service owns orchestration. It must remain independent of delivery and infrastructure adapters.

---

### 4.3 Delivery / Application Adapter Rules

`*-application` modules may depend on:

- `*-application-service`
- own domain-facing DTO mappers
- web libraries
- delivery-specific Spring configuration
- platform web / observability starter if the module is truly delivery-only

`*-application` must not depend on:
- `*-dataaccess`
- `*-messaging`
- other services’ application/delivery modules
- business orchestration code after cleanup

If a `*-application` module currently contains orchestration logic, that logic must be moved into `*-application-service`.

---

### 4.4 Dataaccess Rules

`*-dataaccess` modules may depend on:
- own `*-application-service`
- own `*-domain-core`
- `common-*` modules
- direct persistence libraries

`*-dataaccess` modules must not depend on:
- other services’ `*-dataaccess`
- any `*-messaging`
- any `*-boot`

Prefer direct dependency declaration over broad platform starter usage.

---

### 4.5 Messaging Rules

`*-messaging` modules may depend on:
- own `*-application-service`
- own `*-domain-core`
- `common-*` modules
- Kafka/messaging libraries
- focused messaging-related platform starter if appropriate

`*-messaging` modules must not depend on:
- other services’ `*-messaging`
- any `*-dataaccess`
- any `*-boot`

---

### 4.6 Boot Rules

`*-boot` modules are allowed to depend on:
- own application, application-service, domain-core, dataaccess, messaging
- platform starter modules
- runtime-only integration libraries

`*-boot` modules must not depend on:
- other services’ `*-boot`

Boot is the composition root and should be the main assembly point.

---

### 4.7 Test Scope Rules

Production modules must not declare test libraries in compile/runtime scope.

This includes, but is not limited to:
- JUnit
- Mockito
- AssertJ
- Hamcrest
- `spring-boot-starter-test`
- `spring-kafka-test`
- `spring-batch-test`
- REST Docs test artifacts
- Spring Cloud Stream test binder

---

## 5. Allowed Dependency Matrix

| From \ To | domain-core | application-service | application | dataaccess | messaging | boot | platform starters |
|---|---:|---:|---:|---:|---:|---:|---:|
| domain-core | Yes | No | No | No | No | No | No |
| application-service | Yes | Yes | No | No | No | No | No |
| application | Yes | Yes | Yes | No | No | No | Yes, if delivery-only |
| dataaccess | Yes | Yes | No | Yes | No | No | Prefer no |
| messaging | Yes | Yes | No | No | Yes | No | Yes, focused only |
| boot | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| platform starters | n/a | n/a | n/a | n/a | n/a | n/a | n/a |

Notes:
- `application` here means delivery adapter, not use-case orchestration
- if current `application` modules are mixed, they must be thinned before starter usage is accepted as normal

---

## 6. Layer Clarification for `*-application` vs `*-application-service`

### 6.1 Required Split

The correct split is:

#### `*-application-service`
Owns:
- use-case orchestration
- command/query flow
- business-level validation
- domain coordination
- outbound port interaction

#### `*-application`
Owns:
- controller entrypoints
- request parsing
- DTO mapping
- exception translation
- HTTP/web concerns
- endpoint configuration

---

### 6.2 Smell Definition

If `*-application` and `*-application-service` both contain orchestration logic, the layer split is considered blurred.

Symptoms:
- service flows implemented in both modules
- application module depends on web/runtime and also coordinates domain workflow
- business logic becomes harder to isolate and test
- starter usage in `*-application` pulls framework gravity into orchestration

This is a refactoring target, not an acceptable steady state.

---

### 6.3 Refactoring Direction

When a mixed case is found:
1. identify orchestration methods in `*-application`
2. move orchestration into `*-application-service`
3. leave only delivery/config/DTO translation in `*-application`
4. re-run tests
5. enforce the boundary with ArchUnit and Enforcer

---

## 7. Enforcement Mechanisms

### 7.1 Maven Enforcer

Use Maven Enforcer for module-level dependency guards.

Primary purposes:
- block forbidden module-to-module dependencies
- block starter leakage into inner layers
- block test library leakage into production scope
- ensure dependency convergence sanity

Primary reusable executions:
- `zero-ban-platform-and-adapters-in-domain-core`
- `zero-ban-adapters-in-application-service`
- `zero-ban-cross-service-adapters-in-dataaccess`
- `zero-ban-cross-service-adapters-in-messaging`
- `zero-ban-boot-dependencies-outside-boot`
- `zero-ban-test-libs-in-main-modules`
- `zero-dependency-convergence`

---

### 7.2 ArchUnit

Use ArchUnit for package/class-level rules.

Primary purposes:
- ensure domain packages stay framework-free
- prevent application-service from depending on adapters
- keep Kafka usage in messaging/boot only
- keep JPA annotations out of domain core
- keep controllers in delivery/application packages
- keep boot one-way at package level
- prevent cross-service package coupling where appropriate

Planned architecture test classes:
- `ArchitecturePackages`
- `BaseArchitectureTest`
- `DomainArchitectureTest`
- `ApplicationServiceArchitectureTest`
- `BootArchitectureTest`
- `MessagingArchitectureTest`
- `PersistenceArchitectureTest`
- `WebLayerArchitectureTest`
- `DependencyInjectionArchitectureTest`
- `CrossServiceAdapterIsolationTest`

Location:
- `tests/unit-tests/src/test/java/com/zero/architecture/`

---

## 8. Module Family Mapping

### 8.1 Domain Core
- `common-domain`
- `wagering-domain-core`
- `wallet-domain-core`
- `pool-domain-core`
- `dividend-domain-core`
- `settlement-domain-core`
- `event-domain-core`
- `event-info-domain-core`
- `orchestrator-domain-core`
- `notification-domain-core`

Enforcer:
- apply domain-core purity execution
- apply test-lib scope guard
- apply dependency convergence

ArchUnit:
- domain framework-free
- no adapter dependency
- no JPA annotations

---

### 8.2 Application Service
- `common-application`
- `wagering-application-service`
- `wallet-application-service`
- `pool-application-service`
- `dividend-application-service`
- `settlement-application-service`
- `event-application-service`
- `event-info-application-service`
- `orchestrator-application-service`
- `notification-application-service`

Enforcer:
- apply application-service purity execution
- apply test-lib scope guard
- apply dependency convergence

ArchUnit:
- no adapter dependency
- no web dependency
- no boot dependency

---

### 8.3 Delivery / Application
- `wagering-application`
- `wallet-application`
- `pool-application`
- `dividend-application`
- `settlement-application`
- `event-application`
- `event-info-application`
- `orchestrator-application`
- `notification-application`

Enforcer:
- apply no-boot-dependency-outside-boot
- apply test-lib scope guard
- apply dependency convergence

ArchUnit:
- controllers in application only
- no orchestration logic should remain here after cleanup
- no direct dependency on adapters

---

### 8.4 Dataaccess
- `common-dataaccess`
- `wagering-dataaccess`
- `wallet-dataaccess`
- `pool-dataaccess`
- `dividend-dataaccess`
- `settlement-dataaccess`
- `event-dataaccess`
- `event-info-dataaccess`
- `orchestrator-dataaccess`
- `notification-dataaccess`

Enforcer:
- dataaccess isolation
- no boot dependency outside boot
- test-lib scope guard
- dependency convergence

ArchUnit:
- no cross-service dataaccess dependency
- no boot package dependency

---

### 8.5 Messaging
- `wagering-messaging`
- `wallet-messaging`
- `pool-messaging`
- `dividend-messaging`
- `settlement-messaging`
- `event-messaging`
- `event-info-messaging`
- `orchestrator-messaging`
- `notification-messaging`

Enforcer:
- messaging isolation
- no boot dependency outside boot
- test-lib scope guard
- dependency convergence

ArchUnit:
- Kafka only in messaging/boot
- no cross-service messaging dependency

---

### 8.6 Boot
- `wagering-boot`
- `wallet-boot`
- `pool-boot`
- `dividend-boot`
- `settlement-boot`
- `event-boot`
- `event-info-boot`
- `orchestrator-boot`
- `notification-boot`

Enforcer:
- test-lib scope guard
- dependency convergence

ArchUnit:
- no reverse dependency into boot

---

## 9. Rollout Strategy

### Phase 1 — Foundation
Goal:
- add enforcement scaffolding without full repo-wide hard fail

Tasks:
1. add ArchUnit test suite classes
2. add reusable Maven Enforcer executions in root parent
3. apply enforcement to one or two service families first
4. fix only the selected slice as needed

Initial target families:
- `pool-*`
- `wagering-*`

These are recommended first because they are central to the business flow and likely to expose the main layering issues.

---

### Phase 2 — Extend to Core Service Families
Apply the same enforcement approach to:
- `wallet-*`
- `event-*`
- `event-info-*`
- `settlement-*`
- `dividend-*`

Fix violations by:
- moving orchestration from `*-application` into `*-application-service`
- removing forbidden dependencies
- replacing starter reliance with direct dependencies where appropriate

---

### Phase 3 — Extend to Supporting Services
Apply to:
- `orchestrator-*`
- `notification-*`
- shared infra modules where relevant

Evaluate shared infra modules separately:
- `outbox-framework`
- `saga-framework`
- `kafka-config-data`
- `kafka-consumer`
- `kafka-producer`
- `kafka-model`

These should generally prefer direct dependencies rather than broad starter use.

---

### Phase 4 — CI Hardening
Make selected rules hard-fail in CI for all relevant modules:
- domain-core purity
- application-service purity
- no test libs in production scope
- no boot dependency outside boot

Then gradually tighten:
- cross-service adapter isolation
- Kafka/package purity
- delivery/application thinning rules

---

## 10. Acceptance Criteria

A slice is considered complete when:

1. Maven Enforcer rules are added and wired for the selected modules
2. ArchUnit tests are added and pass for the selected slice
3. selected modules compile
4. no new unrelated refactors are introduced
5. mixed orchestration logic is reduced where identified
6. summary documentation is updated with:
    - files changed
    - rules added
    - violations fixed
    - remaining temporary exceptions

---

## 11. Temporary Exceptions Policy

Temporary exceptions are allowed only when:

- a module is in transitional cleanup
- a dependency cannot yet be removed without broader refactor
- a build/runtime constraint forces a temporary compromise

Requirements for any exception:
- document the exact reason
- keep the exception narrowly scoped
- record the removal plan
- do not silently weaken repo-wide rules

Preferred locations for exception notes:
- inline comment in relevant `pom.xml` or test
- corresponding architecture task markdown
- summary in implementation PR/commit notes

---

## 12. Verification Commands

Typical verification commands for a selected slice should include:

### Maven Enforcer / compile
```bash
mvn -pl <module-list> -am verify