# IntelliJ SARIF Actionable Triage (2026-04-18)

Source: `report_2026-04-18_06-08-09.sarif.json`
Filtered data: `docs/generated/intellij-sarif-actionable-2026-04-18.json`

Actionable findings selected: **220**

Included rules: DataFlowIssue, NullableProblems, MissingSerialAnnotation, VulnerableLibrariesLocal, UnnecessaryModuleDependencyInspection, MavenRedundantVersion, MavenRedundantGroupId, ShellCheck, UNUSED_IMPORT, ResultOfMethodCallIgnored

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
| event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCreatedEvent.java | 6 |
| event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceOpenedEvent.java | 6 |
| scripts/reconcile_pool_requested_sagas.sh | 6 |
| wagering-service/wagering-api/src/main/java/com/zero/wagering/application/grpc/WageringGrpcService.java | 6 |
| common/common-domain/src/main/java/com/zero/common/domain/events/ticket/TicketIssuedData.java | 5 |
| event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/PoolActivatedEvent.java | 5 |
| event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/PoolCancelledEvent.java | 5 |
| event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCancelledEvent.java | 5 |
| event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceClosedEvent.java | 5 |
| event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceResultPublishedEvent.java | 5 |
| orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/RollBetContinuedEvent.java | 5 |
| orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/WorkflowCompletedEvent.java | 5 |
| common/common-domain/src/main/java/com/zero/common/domain/events/bets/PoolRegistrationRequestedData.java | 4 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceCreatedProjectionCommand.java | 4 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceStatusProjectionCommand.java | 4 |
| notification-service/notification-domain/notification-domain-core/src/main/java/com/zero/notification/domain/event/NotificationDispatchedEvent.java | 4 |
| notification-service/notification-domain/notification-domain-core/src/main/java/com/zero/notification/domain/event/NotificationFailedEvent.java | 4 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/DividendDeclaredProjectionCommand.java | 3 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/PoolTotalsProjectionCommand.java | 3 |
| orchestrator-service/orchestrator-api/src/main/java/com/zero/orchestrator/application/api/status/auth/StatusPortalBasicAuthFilter.java | 3 |
| orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/WorkflowFailedEvent.java | 3 |
| wagering-service/wagering-domain/wagering-usecase/src/main/java/com/zero/wagering/domain/application/service/BetPlacementSaga.java | 3 |
| common/common-domain/src/main/java/com/zero/common/domain/shared/Money.java | 2 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/BetRegisteredProjectionCommand.java | 2 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/BetSettledProjectionCommand.java | 2 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceCancelledProjectionCommand.java | 2 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceResultProjectionCommand.java | 2 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/SettlementCompletedProjectionCommand.java | 2 |
| event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/WalletCreditProjectionCommand.java | 2 |
| notification-service/notification-domain/notification-usecase/src/main/java/com/zero/notification/application/port/in/command/ScheduleNotificationCommand.java | 2 |
| orchestrator-service/orchestrator-domain/orchestrator-usecase/src/main/java/com/zero/orchestrator/application/port/in/command/LegSettledCommand.java | 2 |
| orchestrator-service/orchestrator-domain/orchestrator-usecase/src/main/java/com/zero/orchestrator/application/port/in/command/StartWorkflowCommand.java | 2 |
| platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/autoconfigure/ZeroKafkaAutoConfiguration.java | 2 |
| platform/zero-web-starter/src/main/java/com/zero/platform/web/correlation/CorrelationIdFilter.java | 2 |
| scripts/check_event_pipeline.sh | 2 |
| wallet-service/wallet-messaging-adapter/pom.xml | 2 |
| common/common-api/src/main/java/com/zero/common/application/schema/ContractViolationException.java | 1 |

## First 80 Findings (Sample)

| Level | Rule | File | Line | Message |
|---|---|---|---:|---|
| warning | UNUSED_IMPORT | wagering-service/wagering-api/src/main/java/com/zero/wagering/application/grpc/WageringGrpcService.java | 38 | /U/n/u/s/e/d/ /i/m/p/o/r/t/ /'/i/m/p/o/r/t/ /j/a/v/a/./t/i/m/e/./Z/o/n/e/O/f/f/s/e/t/;/'/ |
| warning | UNUSED_IMPORT | wagering-service/wagering-api/src/main/java/com/zero/wagering/application/grpc/WageringGrpcService.java | 37 | /U/n/u/s/e/d/ /i/m/p/o/r/t/ /'/i/m/p/o/r/t/ /j/a/v/a/./t/i/m/e/./I/n/s/t/a/n/t/;/'/ |
| warning | UNUSED_IMPORT | wagering-service/wagering-api/src/main/java/com/zero/wagering/application/grpc/WageringGrpcService.java | 4 | /U/n/u/s/e/d/ /i/m/p/o/r/t/ /'/i/m/p/o/r/t/ /t/o/o/l/s/./j/a/c/k/s/o/n/./c/o/r/e/./t/y/p/e/./T/y/p/e/R/e/f/e/r/e/n/c/e/;/'/ |
| warning | UNUSED_IMPORT | wagering-service/wagering-persistence-adapter/src/main/java/com/zero/wagering/dataaccess/BetDescriptorListConverter.java | 9 | /U/n/u/s/e/d/ /i/m/p/o/r/t/ /'/i/m/p/o/r/t/ /j/a/v/a/./i/o/./I/O/E/x/c/e/p/t/i/o/n/;/'/ |
| warning | UNUSED_IMPORT | wagering-service/wagering-persistence-adapter/src/main/java/com/zero/wagering/dataaccess/PersistedBetListConverter.java | 9 | /U/n/u/s/e/d/ /i/m/p/o/r/t/ /'/i/m/p/o/r/t/ /j/a/v/a/./i/o/./I/O/E/x/c/e/p/t/i/o/n/;/'/ |
| warning | UNUSED_IMPORT | wagering-service/wagering-api/src/main/java/com/zero/wagering/application/grpc/WageringGrpcService.java | 12 | /U/n/u/s/e/d/ /i/m/p/o/r/t/ /'/i/m/p/o/r/t/ /c/o/m/./z/e/r/o/./c/o/m/m/o/n/./d/o/m/a/i/n/./b/e/t/s/./E/x/p/a/n/s/i/o/n/M/o/d/e/;/'/ |
| warning | UNUSED_IMPORT | wagering-service/wagering-api/src/main/java/com/zero/wagering/application/grpc/WageringGrpcService.java | 8 | /U/n/u/s/e/d/ /i/m/p/o/r/t/ /'/i/m/p/o/r/t/ /c/o/m/./z/e/r/o/./c/o/m/m/o/n/./d/o/m/a/i/n/./B/e/t/S/e/l/e/c/t/i/o/n/;/'/ |
| warning | UNUSED_IMPORT | wagering-service/wagering-api/src/main/java/com/zero/wagering/application/web/BetSelectionDto.java | 5 | /U/n/u/s/e/d/ /i/m/p/o/r/t/ /'/i/m/p/o/r/t/ /j/a/k/a/r/t/a/./v/a/l/i/d/a/t/i/o/n/./c/o/n/s/t/r/a/i/n/t/s/./N/o/t/B/l/a/n/k/;/'/ |
| warning | UNUSED_IMPORT | wagering-service/wagering-api/src/main/java/com/zero/wagering/application/grpc/WageringGrpcService.java | 7 | /U/n/u/s/e/d/ /i/m/p/o/r/t/ /'/i/m/p/o/r/t/ /c/o/m/./g/o/o/g/l/e/./p/r/o/t/o/b/u/f/./T/i/m/e/s/t/a/m/p/;/'/ |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 84 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/u/l/l/M/a/r/k/e/d/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 89 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/u/l/l/M/a/r/k/e/d/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/bets/SettlementMaskAdapter.java | 35 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /m/e/t/h/o/d/ /o/v/e/r/r/i/d/e/s/ /m/e/t/h/o/d/ /a/n/n/o/t/a/t/e/d/ /w/i/t/h/ /@/N/o/t/N/u/l/l/ |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/RaceId.java | 13 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /m/e/t/h/o/d/ /o/v/e/r/r/i/d/e/s/ /m/e/t/h/o/d/ /a/n/n/o/t/a/t/e/d/ /w/i/t/h/ /@/N/o/t/N/u/l/l/ |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/autoconfigure/ZeroKafkaAutoConfiguration.java | 43 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/u/l/l/M/a/r/k/e/d/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/TicketId.java | 13 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /m/e/t/h/o/d/ /o/v/e/r/r/i/d/e/s/ /m/e/t/h/o/d/ /a/n/n/o/t/a/t/e/d/ /w/i/t/h/ /@/N/o/t/N/u/l/l/ |
| warning | NullableProblems | platform/zero-web-starter/src/main/java/com/zero/platform/web/correlation/CorrelationIdFilter.java | 23 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/u/l/l/M/a/r/k/e/d/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/AccountId.java | 13 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /m/e/t/h/o/d/ /o/v/e/r/r/i/d/e/s/ /m/e/t/h/o/d/ /a/n/n/o/t/a/t/e/d/ /w/i/t/h/ /@/N/o/t/N/u/l/l/ |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/BetId.java | 27 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /m/e/t/h/o/d/ /o/v/e/r/r/i/d/e/s/ /m/e/t/h/o/d/ /a/n/n/o/t/a/t/e/d/ /w/i/t/h/ /@/N/o/t/N/u/l/l/ |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 84 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/u/l/l/M/a/r/k/e/d/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 43 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/u/l/l/M/a/r/k/e/d/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 71 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/u/l/l/M/a/r/k/e/d/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | orchestrator-service/orchestrator-api/src/main/java/com/zero/orchestrator/application/api/status/auth/StatusPortalBasicAuthFilter.java | 39 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/u/l/l/M/a/r/k/e/d/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 43 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/u/l/l/M/a/r/k/e/d/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 89 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/u/l/l/M/a/r/k/e/d/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/PoolId.java | 13 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /m/e/t/h/o/d/ /o/v/e/r/r/i/d/e/s/ /m/e/t/h/o/d/ /a/n/n/o/t/a/t/e/d/ /w/i/t/h/ /@/N/o/t/N/u/l/l/ |
| warning | NullableProblems | orchestrator-service/orchestrator-api/src/main/java/com/zero/orchestrator/application/api/status/auth/StatusPortalBasicAuthFilter.java | 40 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/u/l/l/M/a/r/k/e/d/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/BetUnit.java | 72 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/o/t/N/u/l/l/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 89 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/u/l/l/M/a/r/k/e/d/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/Money.java | 114 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/o/t/N/u/l/l/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/WalletId.java | 13 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /m/e/t/h/o/d/ /o/v/e/r/r/i/d/e/s/ /m/e/t/h/o/d/ /a/n/n/o/t/a/t/e/d/ /w/i/t/h/ /@/N/o/t/N/u/l/l/ |
| warning | NullableProblems | orchestrator-service/orchestrator-api/src/main/java/com/zero/orchestrator/application/api/status/auth/StatusPortalBasicAuthFilter.java | 38 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/u/l/l/M/a/r/k/e/d/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | common/common-domain/src/main/java/com/zero/common/domain/shared/Money.java | 130 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /m/e/t/h/o/d/ /o/v/e/r/r/i/d/e/s/ /m/e/t/h/o/d/ /a/n/n/o/t/a/t/e/d/ /w/i/t/h/ /@/N/o/t/N/u/l/l/ |
| warning | NullableProblems | platform/zero-web-starter/src/main/java/com/zero/platform/web/correlation/CorrelationIdFilter.java | 24 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/u/l/l/M/a/r/k/e/d/ /p/a/r/a/m/e/t/e/r/ |
| warning | NullableProblems | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/autoconfigure/ZeroKafkaAutoConfiguration.java | 43 | /N/o/t/ /a/n/n/o/t/a/t/e/d/ /p/a/r/a/m/e/t/e/r/ /o/v/e/r/r/i/d/e/s/ /@/N/u/l/l/M/a/r/k/e/d/ /p/a/r/a/m/e/t/e/r/ |
| warning | DataFlowIssue | notification-service/notification-domain/notification-domain-core/src/main/java/com/zero/notification/domain/event/NotificationFailedEvent.java | 16 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/BetRegisteredProjectionCommand.java | 11 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/RollBetContinuedEvent.java | 34 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCreatedEvent.java | 22 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceClosedEvent.java | 24 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/SettlementCompletedProjectionCommand.java | 15 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/WorkflowFailedEvent.java | 12 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceResultProjectionCommand.java | 11 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceClosedEvent.java | 19 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-usecase/src/main/java/com/zero/event/application/port/in/command/OpenRaceCommand.java | 15 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | common/common-domain/src/main/java/com/zero/common/domain/events/bets/PoolRegistrationRequestedData.java | 40 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | common/common-domain/src/main/java/com/zero/common/domain/events/ticket/TicketIssuedData.java | 76 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/PoolActivatedEvent.java | 18 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceResultPublishedEvent.java | 22 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/WalletCreditProjectionCommand.java | 11 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-usecase/src/main/java/com/zero/event/application/port/in/command/CancelRaceCommand.java | 16 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/BetSettledProjectionCommand.java | 15 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/WorkflowCompletedEvent.java | 18 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/DividendDeclaredProjectionCommand.java | 17 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 200 | /A/r/g/u/m/e/n/t/ /'/e/v/e/n/t/T/y/p/e/'/ /m/i/g/h/t/ /b/e/ /n/u/l/l/ |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-usecase/src/main/java/com/zero/orchestrator/application/port/in/command/StartWorkflowCommand.java | 31 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCreatedEvent.java | 25 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-usecase/src/main/java/com/zero/orchestrator/application/port/in/command/FailWorkflowCommand.java | 11 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-usecase/src/main/java/com/zero/event/application/port/in/command/PublishRaceResultCommand.java | 18 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | notification-service/notification-domain/notification-domain-core/src/main/java/com/zero/notification/domain/event/NotificationFailedEvent.java | 15 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/DividendDeclaredProjectionCommand.java | 12 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/WalletCreditProjectionCommand.java | 15 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | settlement-service/settlement-domain/settlement-domain-core/src/main/java/com/zero/settlement/domain/core/PlaceForecastDeadHeatTable.java | 45 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/model/RaceResult.java | 20 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/BetRegisteredProjectionCommand.java | 15 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCreatedEvent.java | 24 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/DividendDeclaredProjectionCommand.java | 13 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceClosedEvent.java | 23 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/PoolActivatedEvent.java | 17 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-info-service/event-info-domain/event-info-usecase/src/main/java/com/zero/eventinfo/application/port/in/command/RaceResultProjectionCommand.java | 16 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceCancelledEvent.java | 19 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceOpenedEvent.java | 20 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceResultPublishedEvent.java | 29 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | notification-service/notification-domain/notification-domain-core/src/main/java/com/zero/notification/domain/event/NotificationDispatchedEvent.java | 15 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 199 | /A/r/g/u/m/e/n/t/ /'/t/o/p/i/c/'/ /m/i/g/h/t/ /b/e/ /n/u/l/l/ |
| warning | DataFlowIssue | event-service/event-domain/event-domain-core/src/main/java/com/zero/event/domain/event/RaceOpenedEvent.java | 22 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | common/common-domain/src/main/java/com/zero/common/domain/events/ticket/TicketIssuedData.java | 75 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | orchestrator-service/orchestrator-domain/orchestrator-domain-core/src/main/java/com/zero/orchestrator/domain/event/RollBetContinuedEvent.java | 44 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | platform/zero-kafka-starter/src/main/java/com/zero/platform/kafka/logging/KafkaMdcRecordInterceptor.java | 202 | /A/r/g/u/m/e/n/t/ /'/f/i/r/s/t/N/o/n/B/l/a/n/k/(/e/r/r/o/r/T/y/p/e/,/ /"/n/o/n/e/"/)/'/ /m/i/g/h/t/ /b/e/ /n/u/l/l/ |
| warning | DataFlowIssue | notification-service/notification-domain/notification-usecase/src/main/java/com/zero/notification/application/port/in/command/ScheduleNotificationCommand.java | 16 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
| warning | DataFlowIssue | notification-service/notification-domain/notification-domain-core/src/main/java/com/zero/notification/domain/event/NotificationFailedEvent.java | 17 | /V/a/r/i/a/b/l/e/ /i/s/ /a/l/r/e/a/d/y/ /a/s/s/i/g/n/e/d/ /t/o/ /t/h/i/s/ /v/a/l/u/e/ |
