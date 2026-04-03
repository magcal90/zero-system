# 016 Runtime Proof After Legacy Removal

Status: Completed on 2026-03-13

## Goal
Prove the platform still works after Kafka-side protobuf legacy is removed.

## Scope
- Full compile/test verification for affected modules.
- Docs verification.
- Runtime verification of the bounded MVP stack.
- Focused event-pipeline checks after the legacy cut.

## Out of Scope
- New feature development.
- Additional architecture changes unrelated to the legacy removal.

## Planned Work
1. Run targeted compile/test verification across the affected services and shared modules.
2. Run `tools/verify-docs.sh`.
3. Run `./scripts/verify_runtime_mvp.sh`.
4. Run focused event-pipeline and DLQ checks if the runtime passes or fails.
5. Record the final state and any remaining blockers.

## Exit Criteria
- Build and docs are green.
- Runtime verifier passes without Kafka-side protobuf compatibility.
- Event pipeline behaves correctly with JSON-only Kafka transport.

## Outcome
- Kafka-side protobuf legacy removal is runtime-proven on the bounded INT-001 flow.
- The latest `./scripts/verify_runtime_mvp.sh` pass completed successfully after the JSON-only consumer fixes.
- Wallet and dividend consumers that previously deserialized unsupported event payloads before checking `eventType` were corrected and regression-covered.

## Verification
- `./scripts/verify_runtime_mvp.sh`
- `./scripts/db_debugger.sh --int001`
- `mvn -pl dividend-service/dividend-messaging-adapter -am test -Dtest=RaceResultConsumerTest,PoolSnapshotConsumerTest -Dsurefire.failIfNoSpecifiedTests=false`
- `mvn -pl wallet-service/wallet-messaging-adapter -am test -Dtest=BetAdjustmentComputedConsumerTest,BetRegisteredConsumerTest,BetRejectedConsumerTest -Dsurefire.failIfNoSpecifiedTests=false`

## Residual Notes
- Aggregate events remain aggregate-scoped (`poolId`) while bet-flow tracing uses `req-int001-1`; lineage is linked with `causationId`.
- Rounding policy remained inconsistent at completion time and is handed off directly to Task 007.
