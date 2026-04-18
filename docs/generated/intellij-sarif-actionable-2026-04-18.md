# IntelliJ SARIF Actionable Triage (2026-04-18)

Source: `report_2026-04-18_06-08-09.sarif.json`
Filtered data: `docs/generated/intellij-sarif-actionable-2026-04-18.json`

Actionable findings selected: **220**

## Counts By Rule

| Rule | Count |
|---|---:|
| DataFlowIssue | 114 |
| ShellCheck | 32 |
| VulnerableLibrariesLocal | 26 |
| NullableProblems | 25 |
| MissingSerialAnnotation | 14 |
| UNUSED_IMPORT | 9 |

## Counts By Top-Level Module

| Module | Count |
|---|---:|
| event-service | 48 |
| scripts | 29 |
| event-info-service | 28 |
| orchestrator-service | 25 |
| common | 20 |
| wagering-service | 17 |
| platform | 16 |
| notification-service | 13 |
| wallet-service | 8 |
| settlement-service | 5 |
| dividend-service | 4 |
| pool-service | 3 |
| ops | 2 |
| tests | 1 |
| tools | 1 |

## Top 40 Files

| File | Count |
|---|---:|
| platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 11 |
| scripts/run_mvp_showcase_products.sh | 9 |
| scripts/db_debugger.sh | 7 |
| wagering-service/wagering-api/src/main/java/com/zero/wagering/application/grpc/WageringGrpcService.java | 6 |
| event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCreatedEvent.java | 6 |
| event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceOpenedEvent.java | 6 |
| scripts/reconcile_pool_requested_sagas.sh | 6 |
| orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/RollBetContinuedEvent.java | 5 |
| event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceClosedEvent.java | 5 |
| common/common-domain/src/main/java/com/zero/common/domain/events/ticket/TicketIssuedData.java | 5 |
| event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/PoolActivatedEvent.java | 5 |
| event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceResultPublishedEvent.java | 5 |
| orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/WorkflowCompletedEvent.java | 5 |
| event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCancelledEvent.java | 5 |
| event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/PoolCancelledEvent.java | 5 |
| notification-service/notification-domain/notification-domain-core/src/main/java/com/zero/notification/domain/event/NotificationFailedEvent.java | 4 |
| common/common-domain/src/main/java/com/zero/common/domain/events/bets/PoolRegistrationRequestedData.java | 4 |
| notification-service/notification-domain/notification-domain-core/src/main/java/com/zero/notification/domain/event/NotificationDispatchedEvent.java | 4 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceStatusProjectionCommand.java | 4 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceCreatedProjectionCommand.java | 4 |
| orchestrator-service/orchestrator-api/src/main/java/com/zero/orchestrator/application/api/status/auth/StatusPortalBasicAuthFilter.java | 3 |
| orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/WorkflowFailedEvent.java | 3 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/DividendDeclaredProjectionCommand.java | 3 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/PoolTotalsProjectionCommand.java | 3 |
| wagering-service/wagering-domain/wagering-usecase/src/main/java/com/zero/wagering/domain/application/service/BetPlacementSaga.java | 3 |
| platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/autoconfigure/ZeroKafkaAutoConfiguration.java | 2 |
| platform/zero-web-starter/src/main/java/com/zero/platform/web/correlation/CorrelationIdFilter.java | 2 |
| common/common-domain/src/main/java/com/zero/common/domain/shared/Money.java | 2 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/BetRegisteredProjectionCommand.java | 2 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/SettlementCompletedProjectionCommand.java | 2 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceResultProjectionCommand.java | 2 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/WalletCreditProjectionCommand.java | 2 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/BetSettledProjectionCommand.java | 2 |
| orchestrator-service/orchestrator-domain/orchestrator-usecase/src/main/java/com/zero/orchestrator/application/port/in/command/StartWorkflowCommand.java | 2 |
| notification-service/notification-domain/notification-usecase/src/main/java/com/zero/notification/application/port/in/command/ScheduleNotificationCommand.java | 2 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceCancelledProjectionCommand.java | 2 |
| orchestrator-service/orchestrator-domain/orchestrator-usecase/src/main/java/com/zero/orchestrator/application/port/in/command/LegSettledCommand.java | 2 |
| wallet-service/wallet-messaging-adapter/pom.xml | 2 |
| scripts/check_event_pipeline.sh | 2 |
| wagering-service/wagering-persistence-adapter/src/main/java/com/zero/wagering/dataaccess/BetDescriptorListConverter.java | 1 |

## First 120 Findings (Sample)

| Level | Rule | File | Line | Message |
|---|---|---|---:|---|
| warning | UNUSED_IMPORT | wagering-service/wagering-api/src/main/java/com/zero/wagering/application/grpc/WageringGrpcService.java | 38 | Unused import 'import java.time.ZoneOffset;' |
| warning | UNUSED_IMPORT | wagering-service/wagering-api/src/main/java/com/zero/wagering/application/grpc/WageringGrpcService.java | 37 | Unused import 'import java.time.Instant;' |
| warning | UNUSED_IMPORT | wagering-service/wagering-api/src/main/java/com/zero/wagering/application/grpc/WageringGrpcService.java | 4 | Unused import 'import tools.jackson.core.type.TypeReference;' |
| warning | UNUSED_IMPORT | wagering-service/wagering-persistence-adapter/src/main/java/com/zero/wagering/dataaccess/BetDescriptorListConverter.java | 9 | Unused import 'import java.io.IOException;' |
| warning | UNUSED_IMPORT | wagering-service/wagering-persistence-adapter/src/main/java/com/zero/wagering/dataaccess/PersistedBetListConverter.java | 9 | Unused import 'import java.io.IOException;' |
| warning | UNUSED_IMPORT | wagering-service/wagering-api/src/main/java/com/zero/wagering/application/grpc/WageringGrpcService.java | 12 | Unused import 'import com.zero.common.domain.bets.ExpansionMode;' |
| warning | UNUSED_IMPORT | wagering-service/wagering-api/src/main/java/com/zero/wagering/application/grpc/WageringGrpcService.java | 8 | Unused import 'import com.zero.common.domain.BetSelection;' |
| warning | UNUSED_IMPORT | wagering-service/wagering-api/src/main/java/com/zero/wagering/application/web/BetSelectionDto.java | 5 | Unused import 'import jakarta.validation.constraints.NotBlank;' |
| warning | UNUSED_IMPORT | wagering-service/wagering-api/src/main/java/com/zero/wagering/application/grpc/WageringGrpcService.java | 7 | Unused import 'import com.google.protobuf.Timestamp;' |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 84 | Not annotated parameter overrides @NullMarked parameter |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 89 | Not annotated parameter overrides @NullMarked parameter |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/bets/SettlementMaskAdapter.java | 35 | Not annotated method overrides method annotated with @NotNull |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/RaceId.java | 13 | Not annotated method overrides method annotated with @NotNull |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/autoconfigure/ZeroKafkaAutoConfiguration.java | 43 | Not annotated parameter overrides @NullMarked parameter |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/TicketId.java | 13 | Not annotated method overrides method annotated with @NotNull |
| warning | NullableProblems | platform/zero-web-starter/src/main/java/com/zero/platform/web/correlation/CorrelationIdFilter.java | 23 | Not annotated parameter overrides @NullMarked parameter |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/AccountId.java | 13 | Not annotated method overrides method annotated with @NotNull |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/BetId.java | 27 | Not annotated method overrides method annotated with @NotNull |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 84 | Not annotated parameter overrides @NullMarked parameter |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 43 | Not annotated parameter overrides @NullMarked parameter |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 71 | Not annotated parameter overrides @NullMarked parameter |
| warning | NullableProblems | orchestrator-service/orchestrator-api/src/main/java/com/zero/orchestrator/application/api/status/auth/StatusPortalBasicAuthFilter.java | 39 | Not annotated parameter overrides @NullMarked parameter |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 43 | Not annotated parameter overrides @NullMarked parameter |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 89 | Not annotated parameter overrides @NullMarked parameter |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/PoolId.java | 13 | Not annotated method overrides method annotated with @NotNull |
| warning | NullableProblems | orchestrator-service/orchestrator-api/src/main/java/com/zero/orchestrator/application/api/status/auth/StatusPortalBasicAuthFilter.java | 40 | Not annotated parameter overrides @NullMarked parameter |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/BetUnit.java | 72 | Not annotated parameter overrides @NotNull parameter |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 89 | Not annotated parameter overrides @NullMarked parameter |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/Money.java | 114 | Not annotated parameter overrides @NotNull parameter |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/WalletId.java | 13 | Not annotated method overrides method annotated with @NotNull |
| warning | NullableProblems | orchestrator-service/orchestrator-api/src/main/java/com/zero/orchestrator/application/api/status/auth/StatusPortalBasicAuthFilter.java | 38 | Not annotated parameter overrides @NullMarked parameter |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/Money.java | 130 | Not annotated method overrides method annotated with @NotNull |
| warning | NullableProblems | platform/zero-web-starter/src/main/java/com/zero/platform/web/correlation/CorrelationIdFilter.java | 24 | Not annotated parameter overrides @NullMarked parameter |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/autoconfigure/ZeroKafkaAutoConfiguration.java | 43 | Not annotated parameter overrides @NullMarked parameter |
| warning | DataFlowIssue | notification-service/notification-domain/notification-domain-core/src/main/java/com/zero/notification/domain/event/NotificationFailedEvent.java | 16 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/BetRegisteredProjectionCommand.java | 11 | Variable is already assigned to this value |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/RollBetContinuedEvent.java | 34 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCreatedEvent.java | 22 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceClosedEvent.java | 24 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/SettlementCompletedProjectionCommand.java | 15 | Variable is already assigned to this value |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/WorkflowFailedEvent.java | 12 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceResultProjectionCommand.java | 11 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceClosedEvent.java | 19 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-usecase/src/main/java/com/zero/event/application/port/in/command/OpenRaceCommand.java | 15 | Variable is already assigned to this value |
| warning | DataFlowIssue | common/common-domain/src/main/java/com/zero/common/domain/events/bets/PoolRegistrationRequestedData.java | 40 | Variable is already assigned to this value |
| warning | DataFlowIssue | common/common-domain/src/main/java/com/zero/common/domain/events/ticket/TicketIssuedData.java | 76 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/PoolActivatedEvent.java | 18 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceResultPublishedEvent.java | 22 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/WalletCreditProjectionCommand.java | 11 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-usecase/src/main/java/com/zero/event/application/port/in/command/CancelRaceCommand.java | 16 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/BetSettledProjectionCommand.java | 15 | Variable is already assigned to this value |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/WorkflowCompletedEvent.java | 18 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/DividendDeclaredProjectionCommand.java | 17 | Variable is already assigned to this value |
| warning | DataFlowIssue | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 200 | Argument 'eventType' might be null |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-usecase/src/main/java/com/zero/orchestrator/application/port/in/command/StartWorkflowCommand.java | 31 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCreatedEvent.java | 25 | Variable is already assigned to this value |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-usecase/src/main/java/com/zero/orchestrator/application/port/in/command/FailWorkflowCommand.java | 11 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-usecase/src/main/java/com/zero/event/application/port/in/command/PublishRaceResultCommand.java | 18 | Variable is already assigned to this value |
| warning | DataFlowIssue | notification-service/notification-domain/notification-domain-core/src/main/java/com/zero/notification/domain/event/NotificationFailedEvent.java | 15 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/DividendDeclaredProjectionCommand.java | 12 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/WalletCreditProjectionCommand.java | 15 | Variable is already assigned to this value |
| warning | DataFlowIssue | settlement-service/settlement-domain/settlement-domain-core/src/main/java/com/zero/settlement/domain/core/PlaceForecastDeadHeatTable.java | 45 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/model/RaceResult.java | 20 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/BetRegisteredProjectionCommand.java | 15 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCreatedEvent.java | 24 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/DividendDeclaredProjectionCommand.java | 13 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceClosedEvent.java | 23 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/PoolActivatedEvent.java | 17 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceResultProjectionCommand.java | 16 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCancelledEvent.java | 19 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceOpenedEvent.java | 20 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceResultPublishedEvent.java | 29 | Variable is already assigned to this value |
| warning | DataFlowIssue | notification-service/notification-domain/notification-domain-core/src/main/java/com/zero/notification/domain/event/NotificationDispatchedEvent.java | 15 | Variable is already assigned to this value |
| warning | DataFlowIssue | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 199 | Argument 'topic' might be null |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceOpenedEvent.java | 22 | Variable is already assigned to this value |
| warning | DataFlowIssue | common/common-domain/src/main/java/com/zero/common/domain/events/ticket/TicketIssuedData.java | 75 | Variable is already assigned to this value |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/RollBetContinuedEvent.java | 44 | Variable is already assigned to this value |
| warning | DataFlowIssue | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 202 | Argument 'firstNonBlank(errorType, "none")' might be null |
| warning | DataFlowIssue | notification-service/notification-domain/notification-usecase/src/main/java/com/zero/notification/application/port/in/command/ScheduleNotificationCommand.java | 16 | Variable is already assigned to this value |
| warning | DataFlowIssue | notification-service/notification-domain/notification-domain-core/src/main/java/com/zero/notification/domain/event/NotificationFailedEvent.java | 17 | Variable is already assigned to this value |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/WorkflowCompletedEvent.java | 17 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceStatusProjectionCommand.java | 17 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceCreatedProjectionCommand.java | 16 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceOpenedEvent.java | 25 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/PoolCancelledEvent.java | 19 | Variable is already assigned to this value |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-usecase/src/main/java/com/zero/orchestrator/application/port/in/command/StartWorkflowCommand.java | 32 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceCancelledProjectionCommand.java | 12 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/PoolTotalsProjectionCommand.java | 13 | Variable is already assigned to this value |
| warning | DataFlowIssue | common/common-domain/src/main/java/com/zero/common/domain/events/bets/PoolRegistrationRequestedData.java | 44 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceStatusProjectionCommand.java | 21 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/PoolActivatedEvent.java | 19 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceCreatedProjectionCommand.java | 21 | Variable is already assigned to this value |
| warning | DataFlowIssue | common/common-domain/src/main/java/com/zero/common/domain/events/ticket/TicketIssuedData.java | 85 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCreatedEvent.java | 26 | Variable is already assigned to this value |
| warning | DataFlowIssue | common/common-domain/src/main/java/com/zero/common/domain/events/bets/PoolRegistrationRequestedData.java | 39 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/PoolCancelledEvent.java | 24 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceResultPublishedEvent.java | 21 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceClosedEvent.java | 20 | Variable is already assigned to this value |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-usecase/src/main/java/com/zero/orchestrator/application/port/in/command/LegSettledCommand.java | 30 | Variable is already assigned to this value |
| warning | DataFlowIssue | notification-service/notification-domain/notification-domain-core/src/main/java/com/zero/notification/domain/event/NotificationDispatchedEvent.java | 18 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCreatedEvent.java | 23 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/PoolActivatedEvent.java | 21 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceStatusProjectionCommand.java | 22 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceCancelledProjectionCommand.java | 11 | Variable is already assigned to this value |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/WorkflowCompletedEvent.java | 23 | Variable is already assigned to this value |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/RollBetContinuedEvent.java | 27 | Variable is already assigned to this value |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/WorkflowFailedEvent.java | 13 | Variable is already assigned to this value |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/RollBetContinuedEvent.java | 25 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCancelledEvent.java | 20 | Variable is already assigned to this value |
| warning | DataFlowIssue | notification-service/notification-domain/notification-usecase/src/main/java/com/zero/notification/application/port/in/command/ScheduleNotificationCommand.java | 15 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceClosedEvent.java | 21 | Variable is already assigned to this value |
| warning | DataFlowIssue | dividend-service/dividend-domain/dividend-domain-core/src/main/java/com/zero/dividend/domain/core/DividendCalculator.java | 212 | Result of 'max' is the same as the second argument making the call meaningless |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/SettlementCompletedProjectionCommand.java | 11 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceStatusProjectionCommand.java | 16 | Variable is already assigned to this value |
| warning | DataFlowIssue | notification-service/notification-domain/notification-domain-core/src/main/java/com/zero/notification/domain/event/NotificationFailedEvent.java | 19 | Variable is already assigned to this value |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/RollBetContinuedEvent.java | 26 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCancelledEvent.java | 22 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCreatedEvent.java | 21 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceOpenedEvent.java | 21 | Variable is already assigned to this value |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/PoolTotalsProjectionCommand.java | 14 | Variable is already assigned to this value |
