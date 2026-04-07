# SPRING-BOOT-4-FEATURE-ADOPTION

## Scope
Tracks targeted adoption of selected Spring Boot 4 / Spring Framework 7 features after core migration closeout.

## SB4-FEAT Slice Summary
| Slice | Theme | Status | Notes |
|---|---|---|---|
| SB4-FEAT-01 | Modular starter cleanup | completed | Replaced remaining `spring-boot-starter-web` usage with `spring-boot-starter-webmvc` in `wallet-api`. |
| SB4-FEAT-02 | springdoc Boot 4 line alignment | completed | Central BOM anchor moved to `springdoc 3.0.1`. |
| SB4-FEAT-03 | OTel-first observability defaults | completed | Added OTel module/exporter deps in `zero-observability-starter` with OTLP endpoint/resource-attrs defaults. |
| SB4-FEAT-04 | API versioning pilot | completed | Event-info API now uses Spring MVC API versioning with `X-API-Version` and controller `version=\"1.0\"`. |
| SB4-FEAT-05 | Declarative HTTP interface pilot | completed | Webhook path in notification service now uses `@HttpExchange` + `HttpServiceProxyFactory`. |
| SB4-FEAT-06 | Spring 7 resilience annotations pilot | completed | Notification webhook adapter path now uses `@Retryable` and `@ConcurrencyLimit` with `@EnableResilientMethods`. |
| SB4-FEAT-07 | `@ConfigurationPropertiesSource` adoption | completed | Adopted on `ObservabilityProperties` and `SchemaRegistryProperties` in `common-api`. |
| SB4-FEAT-08 | Closeout/governance lock | completed | Matrix and uplift plan updated with implemented/deferred split and verification record. |

## Guardrails
1. Keep domain and usecase modules framework-light.
2. Keep starter ownership at `*-boot`/platform starter modules, not in domain modules.
3. Pilot new framework features in one bounded service first, then roll out.

## Verification Baseline
1. `mvn -q -pl platform/zero-platform-bom,platform/zero-observability-starter,wallet-service/wallet-api,notification-service/notification-api,notification-service/notification-boot -am -DskipTests compile`
