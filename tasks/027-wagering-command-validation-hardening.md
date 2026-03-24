# Task 027: Wagering Command Validation Hardening

## Status
Completed.

## Goal
Strengthen wagering command/input validation and normalize API error responses so invalid requests fail deterministically with stable error codes.

## Scope
- Tighten non-blank validation for command fields consumed by wagering flow.
- Enforce required REST payload fields used in bet placement semantics.
- Normalize invalid-request exception mapping in REST layer with explicit `errorCode`.
- Harden Kafka command mapper required text parsing to reject blank values.
- Add/adjust tests for validation and error contract behavior.

## Source Of Truth
1. `tasks/024-mvp-2.0-hardening-slices.md`
2. `wagering-service/wagering-domain/wagering-application-service/src/main/java/com/zero/wagering/domain/application/service/PlaceBetCommand.java`
3. `wagering-service/wagering-application/src/main/java/com/zero/wagering/application/web/WageringExceptionHandler.java`

## Deliverables
- Domain command validation updates:
  - `PlaceBetCommand`: `channel` and `currency` must be non-blank.
  - `BetEntryCommand`: `poolId` must be non-blank.
- REST DTO/handler updates:
  - `BetSelectionDto.poolType` marked `@NotNull`.
  - `WageringExceptionHandler` returns structured `errorCode` for validation and request errors.
- Messaging mapper updates:
  - `PlaceBetCommandMessageMapper` now requires non-blank text for account/channel/currency/poolId.
- Test updates:
  - `WageringRestIntegrationTest` asserts stable `errorCode` for invalid requests.
  - `PlaceBetCommandMessageMapperTest` covers blank required text rejection.

## Verification
- Targeted regression tests:
  - `mvn -pl wagering-service/wagering-application,wagering-service/wagering-domain/wagering-application-service,wagering-service/wagering-messaging -am -Dtest=PlaceBetApplicationServiceTest,WageringRestIntegrationTest,PlaceBetCommandMessageMapperTest,PlaceBetCommandConsumerTest -Dsurefire.failIfNoSpecifiedTests=false test`
  - Pass (`BUILD SUCCESS`).
- Runtime gate:
  - `./scripts/run_int001_happy_path.sh`
  - Pass (`[INT-001] SUCCESS` with healthy services/connectors and settlement projection observed).

## Stop Conditions
- Valid bet placement path regresses due to stricter input validation.
- API error contract for invalid inputs becomes unstable across equivalent failures.
- Messaging path accepts blank mandatory text fields and emits malformed commands.
