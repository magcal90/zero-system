# 015 Kafka Proto Code Removal

Status: Completed

## Goal
Remove Kafka-side production code dependencies on protobuf compatibility paths.

## Scope
- Delete obsolete Kafka protobuf mappers, validators, helpers, and fallbacks.
- Remove unused `common-proto` dependencies from Kafka modules.
- Simplify producer/consumer code to JSON-only Kafka assumptions.

## Out of Scope
- gRPC server/client contract removal.
- Broader refactors unrelated to Kafka transport cleanup.

## Planned Work
1. Inventory Kafka production code that still imports protobuf-generated types or protobuf-specific helpers.
2. Remove unused compatibility paths and dead abstractions.
3. Update module dependencies to drop Kafka-side `common-proto` usage.
4. Rebuild incrementally and resolve compile failures until Kafka modules are JSON-only.

## Exit Criteria
- Kafka runtime code no longer depends on protobuf compatibility code.
- Kafka modules compile without unnecessary `common-proto` coupling.
- Remaining protobuf code is clearly tied to approved gRPC surfaces only.

## Outcome
- Removed Kafka-side protobuf publisher/mapper classes from `common/common-api`.
- Simplified `MessagingAutoConfiguration` and `kafka-producer` to JSON-only Kafka wiring.
- Removed Kafka-side `common-proto` dependencies from the migrated messaging modules while preserving approved gRPC usage in `wagering-api`.
- Converted remaining messaging consumers and their tests in wagering, pool, dividend, settlement, and wallet modules to JSON envelope fixtures and JSON-only constructor wiring.
- Eliminated Kafka production references to `ProtobufEnvelopeMapper`, `ProtobufEventMapper`, `KafkaEventPublisher`, and raw protobuf envelope parsing in the targeted modules.

## Verification
- `mvn -pl common/common-api,infrastructure/kafka/kafka-producer,wallet-service/wallet-messaging-adapter,pool-service/pool-messaging-adapter,dividend-service/dividend-messaging-adapter,settlement-service/settlement-messaging-adapter,wagering-service/wagering-messaging-adapter -am -DskipTests test-compile`
  - Result: `BUILD SUCCESS`

## Residual Risks
- This slice validated compile/test-compile only; it did not rerun the end-to-end runtime verifier.
- Protobuf still exists for approved gRPC surfaces and any remaining non-Kafka compatibility areas outside this slice.

## Next Step
- Proceed to `016-runtime-proof-after-legacy-removal` to prove the JSON-only Kafka path in the live runtime.
