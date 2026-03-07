# Java Class Inventory

Generated on 2025-09-29T04:49:07Z.

This index lists every production Java type in the repository, grouped by module, with a short purpose statement and the specification sources the implementation references.

Module: account-sale-service
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
account-sale-service/src/main/java/com/zero/account/accountsale/AccountSaleServiceApplication.java | AccountSaleServiceApplication | Spring Boot bootstrap for the Account Sale management service. | docs/architecture/ARCHITECTURE.md; docs/design/architecture/CONTEXT-MAP.md

Module: bet-pool-service
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
bet-pool-service/src/main/java/com/zero/betting/betpool/BetPoolServiceApplication.java | BetPoolServiceApplication | Spring Boot bootstrap for the Bet Pool bounded context. | docs/architecture/ARCHITECTURE.md; docs/design/architecture/CONTEXT-MAP.md

Module: common-domain
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
common-domain/src/main/java/com/zero/common/domain/BetSelection.java | BetSelection | Record representing a bet selection payload. | docs/design/domain/rules/bet-rules.md
common-domain/src/main/java/com/zero/common/domain/BetTypeRegistry.java | BetTypeRegistry | Lookup a bet type specification by its code. | docs/design/domain/rules/bet-rules.yaml; docs/schemas/bet-types.schema.json
common-domain/src/main/java/com/zero/common/domain/BetTypeSpec.java | BetTypeSpec | POJO representing one bet type configuration entry. | docs/design/domain/rules/bet-rules.yaml; docs/schemas/bet-types.schema.json
common-domain/src/main/java/com/zero/common/domain/LegSpec.java | LegSpec | Descriptor of leg structure within bet type definitions. | docs/design/domain/rules/bet-rules.yaml; docs/schemas/bet-types.schema.json
common-domain/src/main/java/com/zero/common/domain/SettlementSpec.java | SettlementSpec | Settlement mapping from bet type schema. | docs/design/domain/rules/bet-rules.yaml; docs/schemas/bet-types.schema.json
common-domain/src/main/java/com/zero/common/domain/WinningStrategy.java | WinningStrategy | Strategy interface for evaluating whether selections are winners. | docs/design/domain/rules/settlement-formulas.md
common-domain/src/main/java/com/zero/common/domain/YamlBetTypeRegistry.java | YamlBetTypeRegistry | YAML-backed implementation of the bet type registry. | docs/design/domain/rules/bet-rules.yaml; docs/schemas/bet-types.schema.json
common-domain/src/main/java/com/zero/common/domain/accounts/Account.java | Account | Canonical Account representation generated from docs/schemas/accounts/account.yaml. | docs/architecture/DATA-MODELS.md; docs/schemas/accounts/account.yaml; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
common-domain/src/main/java/com/zero/common/domain/accounts/AccountStatus.java | AccountStatus | Lifecycle state of an Account aggregate as defined in docs/schemas/accounts/account.yaml. | docs/architecture/DATA-MODELS.md; docs/schemas/accounts/account.yaml; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
common-domain/src/main/java/com/zero/common/domain/accounts/Transaction.java | Transaction | Immutable wallet transaction entry matching docs/schemas/accounts/transaction.yaml. | docs/architecture/DATA-MODELS.md; docs/schemas/accounts/account.yaml; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
common-domain/src/main/java/com/zero/common/domain/accounts/TransactionType.java | TransactionType | Ledger transaction classification derived from docs/schemas/accounts/transaction.yaml. | docs/architecture/DATA-MODELS.md; docs/schemas/accounts/account.yaml; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
common-domain/src/main/java/com/zero/common/domain/accounts/Wallet.java | Wallet | Canonical Wallet aggregate derived from docs/schemas/accounts/wallet.yaml. | docs/architecture/DATA-MODELS.md; docs/schemas/accounts/account.yaml; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
common-domain/src/main/java/com/zero/common/domain/accounts/WalletStatus.java | WalletStatus | Wallet lifecycle statuses per docs/schemas/accounts/wallet.yaml. | docs/architecture/DATA-MODELS.md; docs/schemas/accounts/account.yaml; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
common-domain/src/main/java/com/zero/common/domain/bets/Bet.java | Bet | Bet aggregate root generated from docs/schemas/bets/bet.yaml. | docs/design/domain/rules/bet-rules.md; docs/schemas/bets/bet.yaml; docs/schemas/bets/betSelection.yaml
common-domain/src/main/java/com/zero/common/domain/bets/BetStatus.java | BetStatus | Bet lifecycle status per docs/schemas/bets/bet.yaml. | docs/design/domain/rules/bet-rules.md; docs/schemas/bets/bet.yaml; docs/schemas/bets/betSelection.yaml
common-domain/src/main/java/com/zero/common/domain/bets/MultiLegBet.java | MultiLegBet | Aggregate representing a multi-leg bet (Double/Treble/Triple Trio) as per docs/schemas/bets/multiLegBet.yaml. | docs/design/domain/rules/bet-rules.md; docs/schemas/bets/bet.yaml; docs/schemas/bets/betSelection.yaml; docs/schemas/bets/multiLegBet.yaml
common-domain/src/main/java/com/zero/common/domain/bets/MultiLegBetLeg.java | MultiLegBetLeg | Single leg in a multi-leg bet per docs/schemas/bets/multiLegBet.yaml. | docs/design/domain/rules/bet-rules.md; docs/schemas/bets/bet.yaml; docs/schemas/bets/betSelection.yaml; docs/schemas/bets/multiLegBet.yaml
common-domain/src/main/java/com/zero/common/domain/bets/MultiLegBetLegStatus.java | MultiLegBetLegStatus | Per-leg status values for multi-leg bets from docs/schemas/bets/multiLegBet.yaml. | docs/design/domain/rules/bet-rules.md; docs/schemas/bets/bet.yaml; docs/schemas/bets/betSelection.yaml; docs/schemas/bets/multiLegBet.yaml
common-domain/src/main/java/com/zero/common/domain/bets/MultiLegBetProduct.java | MultiLegBetProduct | Supported multi-leg bet product identifiers from docs/schemas/bets/multiLegBet.yaml. | docs/design/domain/rules/bet-rules.md; docs/schemas/bets/bet.yaml; docs/schemas/bets/betSelection.yaml; docs/schemas/bets/multiLegBet.yaml
common-domain/src/main/java/com/zero/common/domain/bets/MultiLegBetStatus.java | MultiLegBetStatus | Multi-leg bet aggregate lifecycle values per docs/schemas/bets/multiLegBet.yaml. | docs/design/domain/rules/bet-rules.md; docs/schemas/bets/bet.yaml; docs/schemas/bets/betSelection.yaml; docs/schemas/bets/multiLegBet.yaml
common-domain/src/main/java/com/zero/common/domain/events/EventEnvelope.java | EventEnvelope | Canonical event envelope representation aligned with common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto. | docs/architecture/event-schema.md; common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto; common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto
common-domain/src/main/java/com/zero/common/domain/events/bets/BetAcceptedData.java | BetAcceptedData | Payload for BetAccepted event (common-proto/src/main/proto/com/zero/events/). | docs/architecture/event-schema.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto
common-domain/src/main/java/com/zero/common/domain/events/bets/BetPlacedData.java | BetPlacedData | Payload for BetPlaced event (common-proto/src/main/proto/com/zero/events/). | docs/architecture/event-schema.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto
common-domain/src/main/java/com/zero/common/domain/events/bets/BetPlacementRequestedData.java | BetPlacementRequestedData | Payload for BetPlacementRequested event (common-proto/src/main/proto/com/zero/events/). | docs/architecture/event-schema.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto
common-domain/src/main/java/com/zero/common/domain/events/bets/BetRejectedData.java | BetRejectedData | Payload for BetRejected event (common-proto/src/main/proto/com/zero/events/). | docs/architecture/event-schema.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto
common-domain/src/main/java/com/zero/common/domain/events/bets/BetRejectedReason.java | BetRejectedReason | Enumerated rejection reasons for bets per common-proto/src/main/proto/com/zero/events/. | docs/architecture/event-schema.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto
common-domain/src/main/java/com/zero/common/domain/events/bets/BetSettledData.java | BetSettledData | Payload for BetSettled event (common-proto/src/main/proto/com/zero/events/). | docs/architecture/event-schema.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto
common-domain/src/main/java/com/zero/common/domain/events/bets/BetSettlementStatus.java | BetSettlementStatus | Outcome classification for BetSettled event payload. | docs/architecture/event-schema.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto
common-domain/src/main/java/com/zero/common/domain/events/wallet/WalletDebitRequestedData.java | WalletDebitRequestedData | Payload representation for wallet debit requests. | docs/architecture/event-schema.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto
common-domain/src/main/java/com/zero/common/domain/events/wallet/WalletDebitedData.java | WalletDebitedData | Payload emitted after wallet debits. | docs/architecture/event-schema.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/common/v1/EventEnvelope.proto
common-domain/src/main/java/com/zero/common/domain/racing/ClubMeeting.java | ClubMeeting | Fixture definition for a club meeting per docs/schemas/racing/clubMeeting.yaml. | docs/architecture/DATA-MODELS.md; docs/schemas/racing/clubMeeting.yaml
common-domain/src/main/java/com/zero/common/domain/racing/ClubMeetingRace.java | ClubMeetingRace | Race entry embedded inside a club meeting per docs/schemas/racing/clubMeeting.yaml. | docs/architecture/DATA-MODELS.md; docs/schemas/racing/clubMeeting.yaml
common-domain/src/main/java/com/zero/common/domain/settlement/Dividend.java | Dividend | Dividend declaration structure generated from docs/schemas/settlement/dividend.yaml. | docs/design/domain/rules/settlement-formulas.md; docs/schemas/settlement/dividend.yaml
common-domain/src/main/java/com/zero/common/domain/settlement/DividendWinningSelection.java | DividendWinningSelection | Winning selection mask/value for a dividend declaration. | docs/design/domain/rules/settlement-formulas.md; docs/schemas/settlement/dividend.yaml
common-domain/src/main/java/com/zero/common/domain/strategies/OrderedEqualsTopNStrategy.java | OrderedEqualsTopNStrategy | Strategy for ordered top-N settlement evaluation. | docs/design/domain/rules/settlement-formulas.md
common-domain/src/main/java/com/zero/common/domain/strategies/SetEqualsTopNStrategy.java | SetEqualsTopNStrategy | Strategy for unordered set-based settlement evaluation. | docs/design/domain/rules/settlement-formulas.md

Module: common-infra
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
common-infra/src/main/java/com/zero/common/infra/grpc/GrpcChannelFactory.java | GrpcChannelFactory | Factory constructing gRPC channels to upstream services. | docs/architecture/ARCHITECTURE.md; docs/design/CLOUD-NATIVE.md
common-infra/src/main/java/com/zero/common/infra/grpc/GrpcClientConfiguration.java | GrpcClientConfiguration | Spring configuration enabling gRPC client connectivity. | docs/architecture/ARCHITECTURE.md; docs/design/CLOUD-NATIVE.md
common-infra/src/main/java/com/zero/common/infra/grpc/GrpcClientProperties.java | GrpcClientProperties | Configuration properties for gRPC client targets. | docs/architecture/ARCHITECTURE.md; docs/design/CLOUD-NATIVE.md
common-infra/src/main/java/com/zero/common/infra/kafka/KafkaProducerConfiguration.java | KafkaProducerConfiguration | Shared configuration for Kafka producers. | docs/architecture/dlq-and-replay.md; docs/architecture/topic-naming.md
common-infra/src/main/java/com/zero/common/infra/kafka/KafkaTopics.java | KafkaTopics | Canonical Kafka topic identifiers aligned with docs/architecture/topic-naming.md. | docs/architecture/dlq-and-replay.md; docs/architecture/topic-naming.md
common-infra/src/main/java/com/zero/common/infra/messaging/EnvelopeMetadata.java | EnvelopeMetadata | Envelope metadata structure for published events. | docs/architecture/event-schema.md
common-infra/src/main/java/com/zero/common/infra/messaging/KafkaEventConsumer.java | for | Base class for Kafka consumers that validates envelope and payload contracts prior to invoking | docs/architecture/dlq-and-replay.md; docs/architecture/event-schema.md; docs/architecture/topic-naming.md
common-infra/src/main/java/com/zero/common/infra/messaging/KafkaEventPublisher.java | KafkaEventPublisher | Kafka publisher that builds and validates event envelopes. | docs/architecture/event-schema.md; docs/architecture/topic-naming.md
common-infra/src/main/java/com/zero/common/infra/messaging/MessagingAutoConfiguration.java | MessagingAutoConfiguration | Auto-configuration that exposes schema validation utilities and Kafka publisher components. | docs/architecture/event-schema.md
common-infra/src/main/java/com/zero/common/infra/schema/ContractViolationException.java | ContractViolationException | Exception thrown when a payload or envelope fails schema validation. | docs/architecture/event-schema.md; docs/architecture/DATA-MODELS.md
common-infra/src/main/java/com/zero/common/infra/schema/EnvelopeValidator.java | EnvelopeValidator | Validates event envelopes against the shared envelope schema. | docs/architecture/event-schema.md; docs/architecture/DATA-MODELS.md
common-infra/src/main/java/com/zero/common/infra/schema/PayloadValidator.java | PayloadValidator | Validates event payloads using schema references resolved from docs/schemas. | docs/architecture/event-schema.md; docs/architecture/DATA-MODELS.md; docs/schemas
common-infra/src/main/java/com/zero/common/infra/schema/SchemaRegistryProperties.java | SchemaRegistryProperties | Configuration properties for resolving JSON schemas under docs/schemas. | docs/architecture/event-schema.md; docs/architecture/DATA-MODELS.md; docs/schemas
common-infra/src/main/java/com/zero/common/infra/schema/SchemaRegistryResolver.java | SchemaRegistryResolver | Loads and caches JSON schema documents from the repository docs/schemas directory. | docs/architecture/event-schema.md; docs/architecture/DATA-MODELS.md; docs/schemas

Module: data-sync-service
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
data-sync-service/src/main/java/com/zero/integration/datasync/DataSyncServiceApplication.java | DataSyncServiceApplication | Spring Boot bootstrap for the Data Sync integration service. | docs/architecture/ARCHITECTURE.md; docs/design/architecture/CONTEXT-MAP.md

Module: event-info-service
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
event-info-service/src/main/java/com/zero/event/eventinfo/EventInfoServiceApplication.java | EventInfoServiceApplication | Spring Boot bootstrap for the Event Info publishing service. | docs/architecture/event-info-api.md; docs/design/architecture/CONTEXT-MAP.md
event-info-service/src/main/java/com/zero/event/eventinfo/application/RaceNotFoundException.java | RaceNotFoundException | Exception thrown when a requested race projection is missing. | docs/architecture/event-info-api.md
event-info-service/src/main/java/com/zero/event/eventinfo/application/RaceQueryService.java | RaceQueryService | Application service exposing race queries for Event Info API. | docs/architecture/event-info-api.md
event-info-service/src/main/java/com/zero/event/eventinfo/application/RaceResultNotReadyException.java | RaceResultNotReadyException | Exception raised when race results are requested before publication. | docs/architecture/event-info-api.md
event-info-service/src/main/java/com/zero/event/eventinfo/domain/PoolStatus.java | PoolStatus | Enum mapping pool lifecycle states surfaced via Event Info. | docs/architecture/event-info-api.md; docs/design/domain/race-state.md
event-info-service/src/main/java/com/zero/event/eventinfo/domain/RacePool.java | RacePool | Pool snapshot for a race including turnover and status. | docs/architecture/event-info-api.md; docs/design/domain/race-state.md; docs/schemas/racing/clubMeeting.yaml
event-info-service/src/main/java/com/zero/event/eventinfo/domain/RaceReadModelRepository.java | RaceReadModelRepository | Repository abstraction for the race read model. | docs/architecture/event-info-api.md; docs/design/domain/race-state.md
event-info-service/src/main/java/com/zero/event/eventinfo/domain/RaceResult.java | RaceResult | Result snapshot including placings and dividends. | docs/architecture/event-info-api.md; docs/design/domain/race-state.md; common-proto/src/main/proto/com/zero/events/; docs/schemas/settlement/dividend.yaml
event-info-service/src/main/java/com/zero/event/eventinfo/domain/RaceResultDividend.java | RaceResultDividend | Dividend information mapped per pool selection. | docs/architecture/event-info-api.md; docs/design/domain/race-state.md; common-proto/src/main/proto/com/zero/events/; docs/schemas/settlement/dividend.yaml
event-info-service/src/main/java/com/zero/event/eventinfo/domain/RaceRunner.java | RaceRunner | Runner projection exposed via Event Info read model. | docs/architecture/event-info-api.md; docs/design/domain/race-state.md; docs/schemas/racing/clubMeeting.yaml
event-info-service/src/main/java/com/zero/event/eventinfo/domain/RaceStatus.java | RaceStatus | Enum modelling race lifecycle per state machine. | docs/architecture/event-info-api.md; docs/design/domain/race-state.md
event-info-service/src/main/java/com/zero/event/eventinfo/domain/RaceView.java | RaceView | Immutable snapshot used by Event Info query service. | docs/architecture/event-info-api.md; docs/design/domain/race-state.md; docs/schemas/racing/clubMeeting.yaml
event-info-service/src/main/java/com/zero/event/eventinfo/infrastructure/InMemoryRaceReadModelRepository.java | InMemoryRaceReadModelRepository | In-memory repository supporting Event Info read model. | docs/architecture/event-info-api.md
event-info-service/src/main/java/com/zero/event/eventinfo/interfaces/EventInfoController.java | EventInfoController | REST controller serving the Event Info API contract. | docs/architecture/event-info-api.md
event-info-service/src/main/java/com/zero/event/eventinfo/interfaces/EventInfoExceptionHandler.java | EventInfoExceptionHandler | REST advice mapping Event Info errors to HTTP responses. | docs/architecture/event-info-api.md
event-info-service/src/main/java/com/zero/event/eventinfo/interfaces/dto/PoolSummaryResponse.java | PoolSummaryResponse | DTO summarising pool state in Event Info responses. | docs/architecture/event-info-api.md
event-info-service/src/main/java/com/zero/event/eventinfo/interfaces/dto/RaceDetailResponse.java | RaceDetailResponse | DTO returning detailed race view through Event Info API. | docs/architecture/event-info-api.md
event-info-service/src/main/java/com/zero/event/eventinfo/interfaces/dto/RaceResultDividendResponse.java | RaceResultDividendResponse | DTO serialising dividend details per pool. | docs/architecture/event-info-api.md
event-info-service/src/main/java/com/zero/event/eventinfo/interfaces/dto/RaceResultResponse.java | RaceResultResponse | DTO serialising race results endpoint payload. | docs/architecture/event-info-api.md
event-info-service/src/main/java/com/zero/event/eventinfo/interfaces/dto/RaceRunnerResponse.java | RaceRunnerResponse | DTO representing runner status in Event Info responses. | docs/architecture/event-info-api.md
event-info-service/src/main/java/com/zero/event/eventinfo/interfaces/dto/RaceSummaryResponse.java | RaceSummaryResponse | DTO summarising race list payload. | docs/architecture/event-info-api.md

Module: event-service
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
event-service/src/main/java/com/zero/event/core/EventServiceApplication.java | EventServiceApplication | Spring Boot bootstrap for the Event lifecycle service. | docs/architecture/ARCHITECTURE.md; docs/design/architecture/CONTEXT-MAP.md

Module: file-processing-service
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
file-processing-service/src/main/java/com/zero/integration/fileprocessing/FileProcessingServiceApplication.java | FileProcessingServiceApplication | Spring Boot bootstrap for the File Processing integration service. | docs/architecture/ARCHITECTURE.md; docs/design/architecture/CONTEXT-MAP.md

Module: logging-monitoring-service
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
logging-monitoring-service/src/main/java/com/zero/integration/loggingmonitoring/LoggingMonitoringServiceApplication.java | LoggingMonitoringServiceApplication | Spring Boot bootstrap for the Logging and Monitoring observability service. | docs/architecture/ARCHITECTURE.md; docs/design/architecture/CONTEXT-MAP.md

Module: notification-service
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
notification-service/src/main/java/com/zero/integration/notification/NotificationServiceApplication.java | NotificationServiceApplication | Spring Boot bootstrap for the Notification integration service. | docs/architecture/ARCHITECTURE.md; docs/design/architecture/CONTEXT-MAP.md

Module: sale-terminal-service
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
sale-terminal-service/src/main/java/com/zero/sale/saleterminal/SaleTerminalServiceApplication.java | SaleTerminalServiceApplication | Spring Boot entry point exposing Sale Terminal interfaces to client channels. | docs/design/architecture/CONTEXT-MAP.md; docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md
sale-terminal-service/src/main/java/com/zero/sale/saleterminal/application/SaleTerminalApplicationService.java | SaleTerminalApplicationService | Application layer orchestrating the submit bet workflow. | docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; docs/schemas/bets/bet.yaml
sale-terminal-service/src/main/java/com/zero/sale/saleterminal/application/SubmitBetCommand.java | SubmitBetCommand | Command object from sale terminals capturing bet submissions. | docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; docs/schemas/bets/bet.yaml
sale-terminal-service/src/main/java/com/zero/sale/saleterminal/application/SubmitBetResult.java | SubmitBetResult | Result returned to terminals after submitting a bet. | docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; docs/schemas/bets/bet.yaml
sale-terminal-service/src/main/java/com/zero/sale/saleterminal/application/WageringGateway.java | WageringGateway | Outbound port for communicating with the Wagering API. | docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; docs/schemas/bets/bet.yaml
sale-terminal-service/src/main/java/com/zero/sale/saleterminal/infrastructure/RestWageringGateway.java | RestWageringGateway | HTTP client adapter from Sale Terminal to Wagering API. | docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md
sale-terminal-service/src/main/java/com/zero/sale/saleterminal/infrastructure/SaleTerminalModuleConfiguration.java | SaleTerminalModuleConfiguration | Wires Sale Terminal application services. | docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md
sale-terminal-service/src/main/java/com/zero/sale/saleterminal/infrastructure/WageringProperties.java | WageringProperties | Configuration for communicating with the Wagering Service REST API. | docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md
sale-terminal-service/src/main/java/com/zero/sale/saleterminal/interfaces/SaleTerminalController.java | SaleTerminalController | REST entry point for physical or online sale terminals to initiate UC-001 Place Bet. | docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; docs/schemas/bets/bet.yaml
sale-terminal-service/src/main/java/com/zero/sale/saleterminal/interfaces/dto/BetSelectionDto.java | BetSelectionDto | DTO reflecting bet selection schema over REST. | docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; docs/schemas/bets/betSelection.yaml
sale-terminal-service/src/main/java/com/zero/sale/saleterminal/interfaces/dto/SubmitBetRequest.java | SubmitBetRequest | Request payload accepted from Sale Terminals. | docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; docs/schemas/bets/betSelection.yaml
sale-terminal-service/src/main/java/com/zero/sale/saleterminal/interfaces/dto/SubmitBetResponse.java | SubmitBetResponse | Response returned back to terminal clients. | docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; docs/schemas/bets/betSelection.yaml

Module: settlement-service
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
settlement-service/src/main/java/com/zero/betting/settlement/SettlementServiceApplication.java | SettlementServiceApplication | Spring Boot bootstrap for the Settlement dividend computation service. | docs/architecture/ARCHITECTURE.md; docs/design/architecture/CONTEXT-MAP.md; docs/design/domain/rules/settlement-formulas.md

Module: wagering-service
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
wagering-service/src/main/java/com/zero/betting/wagering/WageringServiceApplication.java | WageringServiceApplication | Spring Boot bootstrap for the Wagering bounded context. | docs/architecture/topic-naming.md; docs/design/architecture/CONTEXT-MAP.md; docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md
wagering-service/src/main/java/com/zero/betting/wagering/application/PlaceBetApplicationService.java | PlaceBetApplicationService | Application service coordinating bet placement workflow. | docs/architecture/topic-naming.md; docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/
wagering-service/src/main/java/com/zero/betting/wagering/application/PlaceBetCommand.java | PlaceBetCommand | Command capturing a request to place a bet via REST. | docs/architecture/topic-naming.md; docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/
wagering-service/src/main/java/com/zero/betting/wagering/application/PlaceBetResult.java | PlaceBetResult | Response model for place bet use case. | docs/architecture/topic-naming.md; docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/
wagering-service/src/main/java/com/zero/betting/wagering/application/WageringEventGateway.java | WageringEventGateway | Port abstraction for publishing wagering-related events. | docs/architecture/topic-naming.md; docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/
wagering-service/src/main/java/com/zero/betting/wagering/domain/BetFactory.java | BetFactory | Factory responsible for instantiating Bet aggregates. | docs/architecture/topic-naming.md; docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md
wagering-service/src/main/java/com/zero/betting/wagering/domain/BetPlacement.java | BetPlacement | Domain specification capturing the intent to place a bet. | docs/architecture/topic-naming.md; docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md
wagering-service/src/main/java/com/zero/betting/wagering/domain/BetPlacementPolicy.java | BetPlacementPolicy | Bet acceptance rules derived from betting specifications. | docs/architecture/topic-naming.md; docs/design/domain/rules/bet-rules.md; docs/design/domain/rules/bet-rules.yaml; docs/design/USECASES/UC-001-PlaceBet.md
wagering-service/src/main/java/com/zero/betting/wagering/infrastructure/config/WageringModuleConfiguration.java | WageringModuleConfiguration | Wires application and domain services for the Wagering bounded context. | docs/architecture/topic-naming.md; docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md
wagering-service/src/main/java/com/zero/betting/wagering/infrastructure/messaging/KafkaWageringEventGateway.java | KafkaWageringEventGateway | Kafka-backed gateway that emits wagering events. | docs/architecture/dlq-and-replay.md; docs/architecture/topic-naming.md; docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; docs/schemas; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/
wagering-service/src/main/java/com/zero/betting/wagering/interfaces/WageringRestController.java | WageringRestController | REST facade exposing the Place Bet API. | docs/architecture/topic-naming.md; docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; docs/schemas/bets/bet.yaml; docs/schemas/bets/betSelection.yaml
wagering-service/src/main/java/com/zero/betting/wagering/interfaces/dto/BetSelectionDto.java | BetSelectionDto | DTO reflecting bet selection schema over REST. | docs/architecture/topic-naming.md; docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; docs/schemas/bets/bet.yaml; docs/schemas/bets/betSelection.yaml
wagering-service/src/main/java/com/zero/betting/wagering/interfaces/dto/PlaceBetRequest.java | PlaceBetRequest | REST request contract for placing bets. | docs/architecture/topic-naming.md; docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; docs/schemas/bets/bet.yaml; docs/schemas/bets/betSelection.yaml
wagering-service/src/main/java/com/zero/betting/wagering/interfaces/dto/PlaceBetResponse.java | PlaceBetResponse | REST response contract for placing bets. | docs/architecture/topic-naming.md; docs/design/domain/rules/bet-rules.md; docs/design/USECASES/UC-001-PlaceBet.md; docs/schemas/bets/bet.yaml; docs/schemas/bets/betSelection.yaml

Module: wallet-service
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
wallet-service/src/main/java/com/zero/account/wallet/WalletServiceApplication.java | WalletServiceApplication | Spring Boot bootstrap for the Wallet service. | docs/architecture/wallet-api.md; docs/design/architecture/CONTEXT-MAP.md; docs/design/ledger-semantics.md
wallet-service/src/main/java/com/zero/account/wallet/application/DebitCommand.java | DebitCommand | Command triggered on wallet debit requests. | docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/
wallet-service/src/main/java/com/zero/account/wallet/application/WalletDebitApplicationService.java | WalletDebitApplicationService | Application service orchestrating wallet debits. | docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/
wallet-service/src/main/java/com/zero/account/wallet/application/WalletDebitResult.java | WalletDebitResult | Result returned after executing a wallet debit. | docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/
wallet-service/src/main/java/com/zero/account/wallet/application/WalletEventPublisher.java | WalletEventPublisher | Outbound port for publishing wallet domain events. | docs/architecture/dlq-and-replay.md; docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/
wallet-service/src/main/java/com/zero/account/wallet/domain/CurrencyMismatchException.java | CurrencyMismatchException | Raised when a debit request currency does not match the wallet ledger currency. | docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
wallet-service/src/main/java/com/zero/account/wallet/domain/InsufficientFundsException.java | InsufficientFundsException | Thrown when a debit would drive the wallet balance below zero. | docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
wallet-service/src/main/java/com/zero/account/wallet/domain/WalletLedger.java | WalletLedger | Ledger port ensuring debits align with ledger semantics. | docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
wallet-service/src/main/java/com/zero/account/wallet/domain/WalletLedgerEntry.java | WalletLedgerEntry | Immutable view of a wallet ledger transaction outcome. | docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
wallet-service/src/main/java/com/zero/account/wallet/domain/WalletNotFoundException.java | WalletNotFoundException | Thrown when the ledger has no state for the requested wallet identifier. | docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
wallet-service/src/main/java/com/zero/account/wallet/domain/WalletTransactionType.java | WalletTransactionType | Enum describing wallet transaction classifications. | docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
wallet-service/src/main/java/com/zero/account/wallet/infrastructure/WalletModuleConfiguration.java | WalletModuleConfiguration | Wallet service wiring for application services. | docs/architecture/wallet-api.md; docs/design/ledger-semantics.md
wallet-service/src/main/java/com/zero/account/wallet/infrastructure/messaging/KafkaWalletEventPublisher.java | KafkaWalletEventPublisher | Kafka-backed wallet event publisher implementation. | docs/architecture/dlq-and-replay.md; docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/
wallet-service/src/main/java/com/zero/account/wallet/infrastructure/messaging/WalletDebitRequestedConsumer.java | WalletDebitRequestedConsumer | Kafka consumer processing wallet debit requests. | docs/architecture/dlq-and-replay.md; docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; common-proto/src/main/proto/com/zero/events/; common-proto/src/main/proto/com/zero/events/
wallet-service/src/main/java/com/zero/account/wallet/infrastructure/persistence/JpaWalletLedger.java | JpaWalletLedger | JPA-backed ledger implementation applying debits. | docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
wallet-service/src/main/java/com/zero/account/wallet/infrastructure/persistence/WalletEntity.java | WalletEntity | JPA entity modelling wallet persistence. | docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
wallet-service/src/main/java/com/zero/account/wallet/infrastructure/persistence/WalletJpaRepository.java | WalletJpaRepository | Repository for wallet entities. | docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
wallet-service/src/main/java/com/zero/account/wallet/infrastructure/persistence/WalletTransactionEntity.java | WalletTransactionEntity | JPA entity representing ledger transactions. | docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml
wallet-service/src/main/java/com/zero/account/wallet/infrastructure/persistence/WalletTransactionJpaRepository.java | WalletTransactionJpaRepository | Repository for wallet transactions. | docs/architecture/wallet-api.md; docs/design/ledger-semantics.md; docs/schemas/accounts/transaction.yaml; docs/schemas/accounts/wallet.yaml

Module: web-publisher-service
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
web-publisher-service/src/main/java/com/zero/integration/webpublisher/WebPublisherServiceApplication.java | WebPublisherServiceApplication | Spring Boot bootstrap for the Web Publisher streaming service. | docs/architecture/ARCHITECTURE.md; docs/design/architecture/CONTEXT-MAP.md

Module: workflow-orchestrator-service
Path | Class | Purpose | Specs
---- | ----- | ------- | -----
workflow-orchestrator-service/src/main/java/com/zero/integration/workflow/WorkflowOrchestratorServiceApplication.java | WorkflowOrchestratorServiceApplication | Spring Boot bootstrap for the Workflow Orchestrator integration service. | docs/architecture/ARCHITECTURE.md; docs/design/architecture/CONTEXT-MAP.md
