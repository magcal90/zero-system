# ZERO-SPRING-BOOT-4-BLUEPRINT

This document is a ready-to-drop blueprint for integrating the Zero Project with Spring Boot 4 while preserving Clean Architecture, Hexagonal Architecture, and Domain-Driven Design.

Implementation status note:
- This document is the target architecture blueprint.
- Actual implemented slice-by-slice state is tracked in `docs/plans/SPRING-BOOT-4-MIGRATION-PLAN.md`.
- Transitional `common/*` taxonomy decisions are tracked in `docs/architecture/platform/COMMON-TAXONOMY-ALIGNMENT.md`.

It is written for a multi-module Maven monorepo and assumes the Zero Project contains multiple bounded-context services such as wagering, wallet, pool, settlement, event, event-info, orchestrator, notification, sale-terminal, and online-sale.

---

## 1. Objectives

The purpose of adopting Spring Boot 4 in Zero Project is not just to upgrade framework versions. The real goal is to establish a consistent platform layer for:

- service bootstrapping
- REST and HTTP client integration
- Kafka messaging conventions
- observability and tracing
- security defaults
- exception handling and API behavior
- configuration binding
- test harnesses and integration patterns

The domain model and betting rules should remain framework-light and isolated from Spring Boot.

---

## 2. Core Architectural Rule

Use this dependency direction everywhere:

```text
boot -> adapters -> application -> domain
```

Interpretation:

- `domain` contains entities, value objects, domain services, policies, invariants
- `application` contains use cases, ports, orchestration within the bounded context
- `adapters` contains REST, Kafka, persistence, external client implementations
- `boot` is the composition root and runtime wiring layer

Non-negotiable rules:

- no Spring Boot dependency in domain core
- no controller calling repository directly
- no JPA entity as domain aggregate
- no OpenAPI DTO reused as domain object
- no messaging listener directly mutating persistence models without going through application use cases

---

## 3. Target Repository Tree

```text
zero-system/
  pom.xml

  platform/
    zero-platform-bom/
      pom.xml
    zero-spring-boot-starter/
      pom.xml
      src/main/java/com/zero/platform/boot/
    zero-web-starter/
      pom.xml
      src/main/java/com/zero/platform/web/
    zero-kafka-starter/
      pom.xml
      src/main/java/com/zero/platform/kafka/
    zero-observability-starter/
      pom.xml
      src/main/java/com/zero/platform/observability/
    zero-security-starter/
      pom.xml
      src/main/java/com/zero/platform/security/
    zero-test-starter/
      pom.xml
      src/main/java/com/zero/platform/test/

  common/
    common-domain/
      pom.xml
    common-events/
      pom.xml
    common-api/
      pom.xml
    common-security/
      pom.xml
    common-test-fixtures/
      pom.xml

  wagering-service/
    pom.xml
    wagering-boot/
      pom.xml
      src/main/java/com/zero/wagering/boot/
      src/main/resources/
    wagering-api/
      pom.xml
    wagering-domain/
      wagering-domain-core/
        pom.xml
      wagering-usecase/
        pom.xml
    wagering-persistence-adapter/
      pom.xml
    wagering-messaging-adapter/
      pom.xml
    wagering-api-contract/
      pom.xml

  wallet-service/
  pool-service/
  settlement-service/
  event-service/
  event-info-service/
  orchestrator-service/
  notification-service/
  sale-terminal-service/
  online-sale-service/

  docs/
    architecture/
    adr/
    contracts/

  tests/
    unit-tests/
    integration-tests/
    contract-tests/
```

---

## 4. Platform Modules

### 4.1 `zero-platform-bom`

This module centralizes versions for:

- Spring Boot 4
- Spring Cloud aligned release train
- PostgreSQL driver
- Kafka client and Spring Kafka
- Micrometer / OpenTelemetry
- Testcontainers
- ArchUnit
- OpenAPI tooling
- Jackson add-ons
- build plugins

This should be the only place where platform versions are pinned.

### 4.2 `zero-spring-boot-starter`

Purpose:

- common runtime conventions for all services

Contents:

- `Clock` bean
- ULID generator bean
- common exception handling
- Problem Details / RFC 7807 support
- request correlation ID filter
- common Jackson customizer
- validation error formatting
- common audit context holder

### 4.3 `zero-web-starter`

Purpose:

- standardize web behavior and internal HTTP clients

Contents:

- API versioning conventions
- common `RestClient.Builder`
- HTTP interface client setup
- request timeout config
- global web exception advice
- standard MVC config
- pagination defaults
- request logging boundaries

### 4.4 `zero-kafka-starter`

Purpose:

- standardize event production and consumption

Contents:

- producer factory
- consumer factory
- dead-letter topic defaults
- retry and backoff policy
- idempotent consumer helper
- topic naming validator
- event envelope validator
- message header conventions
- common serializer/deserializer wiring

### 4.5 `zero-observability-starter`

Purpose:

- make observability mandatory and consistent

Contents:

- Actuator defaults
- Micrometer registry setup
- OTLP/OpenTelemetry export config
- trace/span correlation in logs
- common meter tags
- readiness and liveness indicators

### 4.6 `zero-security-starter`

Purpose:

- centralize common security configuration

Contents:

- shared filter chain defaults
- service-to-service auth helper
- admin/customer endpoint segregation conventions
- common security headers
- token extraction helpers

### 4.7 `zero-test-starter`

Purpose:

- reduce repeated test boilerplate

Contents:

- Testcontainers base classes
- Kafka integration harness
- PostgreSQL test wiring
- JSON assertion helpers
- event golden-file helpers
- contract-test support utilities

---

## 5. Root Parent POM

Suggested root `pom.xml`:

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.zero</groupId>
    <artifactId>zero-system</artifactId>
    <version>1.0.0-SNAPSHOT</version>
    <packaging>pom</packaging>

    <modules>
        <module>platform/zero-platform-bom</module>
        <module>platform/zero-spring-boot-starter</module>
        <module>platform/zero-web-starter</module>
        <module>platform/zero-kafka-starter</module>
        <module>platform/zero-observability-starter</module>
        <module>platform/zero-security-starter</module>
        <module>platform/zero-test-starter</module>

        <module>common/common-domain</module>
        <module>common/common-events</module>
        <module>common/common-api</module>
        <module>common/common-security</module>
        <module>common/common-test-fixtures</module>

        <module>wagering-service</module>
        <module>wallet-service</module>
        <module>pool-service</module>
        <module>settlement-service</module>
        <module>event-service</module>
        <module>event-info-service</module>
        <module>orchestrator-service</module>
        <module>notification-service</module>
        <module>sale-terminal-service</module>
        <module>online-sale-service</module>
    </modules>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>com.zero</groupId>
                <artifactId>zero-platform-bom</artifactId>
                <version>${project.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>
</project>
```

---

## 6. Sample BOM POM

Suggested `platform/zero-platform-bom/pom.xml`:

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.zero</groupId>
        <artifactId>zero-system</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>zero-platform-bom</artifactId>
    <packaging>pom</packaging>

    <properties>
        <java.version>17</java.version>
        <spring-boot.version>4.0.5</spring-boot.version>
        <spring-cloud.version>2025.1.1</spring-cloud.version>
        <postgresql.version>42.7.7</postgresql.version>
        <archunit.version>1.4.1</archunit.version>
        <testcontainers.version>1.21.3</testcontainers.version>
        <springdoc.version>2.8.13</springdoc.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-dependencies</artifactId>
                <version>${spring-boot.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>

            <dependency>
                <groupId>org.springframework.cloud</groupId>
                <artifactId>spring-cloud-dependencies</artifactId>
                <version>${spring-cloud.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>

            <dependency>
                <groupId>org.postgresql</groupId>
                <artifactId>postgresql</artifactId>
                <version>${postgresql.version}</version>
            </dependency>

            <dependency>
                <groupId>com.tngtech.archunit</groupId>
                <artifactId>archunit-junit5</artifactId>
                <version>${archunit.version}</version>
            </dependency>

            <dependency>
                <groupId>org.testcontainers</groupId>
                <artifactId>testcontainers-bom</artifactId>
                <version>${testcontainers.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>

            <dependency>
                <groupId>org.springdoc</groupId>
                <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
                <version>${springdoc.version}</version>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <build>
        <pluginManagement>
            <plugins>
                <plugin>
                    <groupId>org.springframework.boot</groupId>
                    <artifactId>spring-boot-maven-plugin</artifactId>
                    <version>${spring-boot.version}</version>
                </plugin>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-compiler-plugin</artifactId>
                    <version>3.14.1</version>
                    <configuration>
                        <release>${java.version}</release>
                    </configuration>
                </plugin>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-surefire-plugin</artifactId>
                    <version>3.5.4</version>
                </plugin>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-failsafe-plugin</artifactId>
                    <version>3.5.4</version>
                </plugin>
            </plugins>
        </pluginManagement>
    </build>
</project>
```

---

## 7. Service Aggregator POM Example

Suggested `wagering-service/pom.xml`:

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.zero</groupId>
        <artifactId>zero-system</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>wagering-service</artifactId>
    <packaging>pom</packaging>

    <modules>
        <module>wagering-boot</module>
        <module>wagering-api</module>
        <module>wagering-domain/wagering-domain-core</module>
        <module>wagering-domain/wagering-usecase</module>
        <module>wagering-persistence-adapter</module>
        <module>wagering-messaging-adapter</module>
        <module>wagering-api-contract</module>
    </modules>
</project>
```

---

## 8. Sample Service Boot Module POM

Suggested `wagering-service/wagering-boot/pom.xml`:

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.zero</groupId>
        <artifactId>wagering-service</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>wagering-boot</artifactId>

    <dependencies>
        <dependency>
            <groupId>com.zero</groupId>
            <artifactId>zero-spring-boot-starter</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.zero</groupId>
            <artifactId>zero-web-starter</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.zero</groupId>
            <artifactId>zero-kafka-starter</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.zero</groupId>
            <artifactId>zero-observability-starter</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.zero</groupId>
            <artifactId>zero-security-starter</artifactId>
            <version>${project.version}</version>
        </dependency>

        <dependency>
            <groupId>com.zero</groupId>
            <artifactId>wagering-api</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.zero</groupId>
            <artifactId>wagering-persistence-adapter</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.zero</groupId>
            <artifactId>wagering-messaging-adapter</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.zero</groupId>
            <artifactId>wagering-api-contract</artifactId>
            <version>${project.version}</version>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

---

## 9. Sample Domain Core POM

Suggested `wagering-service/wagering-domain/wagering-domain-core/pom.xml`:

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.zero</groupId>
        <artifactId>wagering-service</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>wagering-domain-core</artifactId>

    <dependencies>
        <dependency>
            <groupId>com.zero</groupId>
            <artifactId>common-domain</artifactId>
            <version>${project.version}</version>
        </dependency>
    </dependencies>
</project>
```

The important point is what is not here:

- no `spring-boot-starter-*`
- no JPA dependency
- no web dependency
- no Kafka dependency

---

## 10. Sample Platform Starter POM

Suggested `platform/zero-spring-boot-starter/pom.xml`:

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.zero</groupId>
        <artifactId>zero-system</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>zero-spring-boot-starter</artifactId>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>
    </dependencies>
</project>
```

---

## 11. Starter Module Templates

### 11.1 `zero-spring-boot-starter`

Suggested package tree:

```text
com.zero.platform.boot
  autoconfigure/
    ZeroCoreAutoConfiguration.java
  error/
    GlobalProblemDetailHandler.java
    ValidationErrorResponseFactory.java
  json/
    ZeroJacksonCustomizer.java
  time/
    ClockConfiguration.java
  id/
    UlidConfiguration.java
  web/
    CorrelationIdFilter.java
```

Sample auto-configuration:

```java
package com.zero.platform.boot.autoconfigure;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ZeroCoreAutoConfiguration {

    @Bean
    public Clock systemClock() {
        return Clock.systemUTC();
    }
}
```

### 11.2 `zero-web-starter`

Suggested package tree:

```text
com.zero.platform.web
  autoconfigure/
    ZeroWebAutoConfiguration.java
  client/
    RestClientConfiguration.java
  versioning/
    ApiVersionConfiguration.java
  error/
    WebExceptionHandler.java
```

Sample `RestClient` configuration:

```java
package com.zero.platform.web.client;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfiguration {

    @Bean
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }
}
```

### 11.3 `zero-kafka-starter`

Suggested package tree:

```text
com.zero.platform.kafka
  autoconfigure/
    ZeroKafkaAutoConfiguration.java
  producer/
    KafkaProducerConfiguration.java
  consumer/
    KafkaConsumerConfiguration.java
  governance/
    TopicNamingValidator.java
  retry/
    DeadLetterConfiguration.java
```

### 11.4 `zero-observability-starter`

Suggested package tree:

```text
com.zero.platform.observability
  autoconfigure/
    ZeroObservabilityAutoConfiguration.java
  metrics/
    CommonMeterTagsConfiguration.java
  tracing/
    TraceCorrelationConfiguration.java
  health/
    ReadinessContributorConfiguration.java
```

### 11.5 `zero-security-starter`

Suggested package tree:

```text
com.zero.platform.security
  autoconfigure/
    ZeroSecurityAutoConfiguration.java
  config/
    SecurityHeadersConfiguration.java
  auth/
    TokenExtractor.java
    ServicePrincipalResolver.java
```

### 11.6 `zero-test-starter`

Suggested package tree:

```text
com.zero.platform.test
  containers/
    AbstractPostgresIntegrationTest.java
    AbstractKafkaIntegrationTest.java
  json/
    JsonAssertions.java
  events/
    EventGoldenFileAssertions.java
  contract/
    ContractFixtureLoader.java
```

---

## 12. Sample Boot Application Template

Suggested `WageringBootApplication.java`:

```java
package com.zero.wagering.boot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class WageringBootApplication {

    public static void main(String[] args) {
        SpringApplication.run(WageringBootApplication.class, args);
    }
}
```

---

## 13. Sample Configuration Properties Template

Suggested `WageringProperties.java`:

```java
package com.zero.wagering.boot.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "zero.wagering")
public class WageringProperties {

    private int maxSelectionsPerBet;
    private Duration betTimeout;
    private boolean enableEarlyCutoff;

    public int getMaxSelectionsPerBet() {
        return maxSelectionsPerBet;
    }

    public void setMaxSelectionsPerBet(int maxSelectionsPerBet) {
        this.maxSelectionsPerBet = maxSelectionsPerBet;
    }

    public Duration getBetTimeout() {
        return betTimeout;
    }

    public void setBetTimeout(Duration betTimeout) {
        this.betTimeout = betTimeout;
    }

    public boolean isEnableEarlyCutoff() {
        return enableEarlyCutoff;
    }

    public void setEnableEarlyCutoff(boolean enableEarlyCutoff) {
        this.enableEarlyCutoff = enableEarlyCutoff;
    }
}
```

Suggested `application.yml`:

```yaml
spring:
  application:
    name: wagering-service

zero:
  wagering:
    max-selections-per-bet: 64
    bet-timeout: 3s
    enable-early-cutoff: true

management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus
  endpoint:
    health:
      probes:
        enabled: true
```

---

## 14. Sample HTTP Client Template

Suggested client port in application layer:

```java
package com.zero.wagering.application.port.out;

import com.zero.wagering.application.command.DebitWalletCommand;
import com.zero.wagering.application.result.DebitWalletResult;

public interface WalletClientPort {
    DebitWalletResult debit(DebitWalletCommand command);
}
```

Suggested HTTP adapter in boot or adapter layer:

```java
package com.zero.wagering.boot.client;

import com.zero.wagering.application.command.DebitWalletCommand;
import com.zero.wagering.application.port.out.WalletClientPort;
import com.zero.wagering.application.result.DebitWalletResult;
import org.springframework.web.client.RestClient;

public class HttpWalletClient implements WalletClientPort {

    private final RestClient restClient;

    public HttpWalletClient(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public DebitWalletResult debit(DebitWalletCommand command) {
        return restClient.post()
                .uri("/internal/api/v1/wallet/debits")
                .body(command)
                .retrieve()
                .body(DebitWalletResult.class);
    }
}
```

---

## 15. Sample Controller Template

```java
package com.zero.wagering.boot.api;

import com.zero.wagering.application.port.in.PlaceBetUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/customer/api/v1/bets")
public class PlaceBetController {

    private final PlaceBetUseCase placeBetUseCase;

    public PlaceBetController(PlaceBetUseCase placeBetUseCase) {
        this.placeBetUseCase = placeBetUseCase;
    }

    @PostMapping
    public ResponseEntity<PlaceBetResponse> place(@RequestBody PlaceBetRequest request) {
        var result = placeBetUseCase.placeBet(request.toCommand());
        return ResponseEntity.ok(PlaceBetResponse.from(result));
    }
}
```

Key point:

- controller uses API DTOs
- use case uses commands/results
- domain stays unaware of controller, JSON, HTTP, and Spring MVC

---

## 16. Observability Standard

Every service should expose:

- `/actuator/health`
- `/actuator/health/liveness`
- `/actuator/health/readiness`
- `/actuator/info`
- `/actuator/prometheus`

Mandatory log and trace fields:

- `traceId`
- `spanId`
- `service`
- `ticketId` when available
- `betId` when available
- `accountId` when available
- `raceId` when available

Recommended standard JSON log shape:

```json
{
  "timestamp": "2026-03-28T12:00:00Z",
  "level": "INFO",
  "service": "wagering-service",
  "traceId": "...",
  "spanId": "...",
  "ticketId": "...",
  "betId": "...",
  "message": "Bet accepted"
}
```

---

## 17. Recommended ArchUnit Rules

Create enforcement tests for:

- domain packages must not depend on Spring
- domain packages must not depend on adapter packages
- controllers must not access repositories directly
- messaging listeners must depend on application ports, not persistence models
- JPA entities must stay inside dataaccess packages
- DTOs must stay inside api-contract or boot adapter packages

Suggested policy file names:

- `DomainIsolationArchitectureTest`
- `ControllerBoundaryArchitectureTest`
- `PersistenceBoundaryArchitectureTest`
- `MessagingBoundaryArchitectureTest`

---

## 18. Suggested Migration Order

### Phase 1: platform foundation

- create BOM
- create starters
- move shared conventions into starters
- align Java level

### Phase 2: low-risk service migration

Migrate one simpler service first:

- `event-info-service` or `notification-service`

This validates:

- BOM import
- Boot 4 plugin and dependency alignment
- logging and tracing
- actuator behavior
- starter packaging

### Phase 3: internal HTTP modernization

- standardize on `RestClient`
- introduce typed internal HTTP adapters
- stop new `RestTemplate` usage

### Phase 4: transactional services

- migrate `wallet-service`
- migrate `wagering-service`
- migrate `pool-service`

### Phase 5: highest domain complexity

- migrate `settlement-service`
- migrate `orchestrator-service`

### Phase 6: hardening

- serialization compatibility review
- event contract tests
- soak and recovery tests
- saga failure path tests

---

## 19. Initial Backlog

Suggested first backlog items:

- `PLAT-001` Create `zero-platform-bom`
- `PLAT-002` Create `zero-spring-boot-starter`
- `PLAT-003` Create `zero-web-starter`
- `PLAT-004` Create `zero-kafka-starter`
- `PLAT-005` Create `zero-observability-starter`
- `PLAT-006` Create `zero-security-starter`
- `PLAT-007` Create `zero-test-starter`
- `ARCH-001` Add ArchUnit enforcement for domain isolation
- `BOOT4-001` Migrate `event-info-service`
- `BOOT4-002` Migrate `notification-service`
- `BOOT4-003` Standardize actuator, metrics, and tracing
- `BOOT4-004` Build serialization regression suite

---

## 20. Final Recommendation

For Zero Project, Spring Boot 4 should be adopted as a platform discipline, not just a framework version.

The success criteria are:

- one Boot entry module per service
- one internal platform starter stack
- framework-light domain
- clear adapter boundaries
- consistent sync and async integration patterns
- mandatory observability
- enforceable architecture tests

If followed properly, this will make the repo easier to scale, easier to govern, easier for AI-assisted coding tools to work with, and much safer to evolve.
