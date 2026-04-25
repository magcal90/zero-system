# Module Architecture and Completeness Grades (2026-04-19)

Scale: 0-100. Scores combine current repo state, enforcement posture, runtime/readiness coverage, and module maturity.

| Module | Architecture | Completeness | Notes |
|---|---:|---:|---|
| platform | 88 | 92 |  |
| platform/zero-platform-bom | 91 | 89 |  |
| platform/zero-spring-boot-starter | 90 | 89 |  |
| platform/zero-web-starter | 90 | 89 |  |
| platform/zero-kafka-starter | 90 | 89 |  |
| platform/zero-observability-starter | 90 | 89 |  |
| platform/zero-test-starter | 90 | 89 |  |
| common-proto | 69 | 72 | relevant but reduced centrality |
| common | 88 | 91 |  |
| common/common-api | 88 | 84 | delivery boundary |
| common/common-persistence-adapter | 85 | 82 | infra adapter |
| common/common-domain | 88 | 80 |  |
| wagering-service | 88 | 94 |  |
| wagering-service/wagering-api | 86 | 86 | delivery boundary |
| wagering-service/wagering-domain | 80 | 80 |  |
| wagering-service/wagering-domain/wagering-usecase | 88 | 85 | orchestration layer |
| wagering-service/wagering-domain/wagering-domain-core | 88 | 84 | domain purity generally strong |
| wagering-service/wagering-persistence-adapter | 86 | 84 | infra adapter |
| wagering-service/wagering-messaging-adapter | 87 | 86 | event adapter |
| wagering-service/wagering-boot | 89 | 92 | composition root/runtime |
| pool-service | 88 | 92 |  |
| pool-service/pool-api | 86 | 85 | delivery boundary |
| pool-service/pool-boot | 89 | 91 | composition root/runtime |
| pool-service/pool-domain | 80 | 80 |  |
| pool-service/pool-domain/pool-usecase | 88 | 84 | orchestration layer |
| pool-service/pool-domain/pool-domain-core | 88 | 82 | domain purity generally strong |
| pool-service/pool-persistence-adapter | 86 | 84 | infra adapter |
| pool-service/pool-messaging-adapter | 86 | 84 | event adapter |
| dividend-service | 87 | 88 |  |
| dividend-service/dividend-api | 85 | 84 | delivery boundary |
| dividend-service/dividend-boot | 88 | 88 | composition root/runtime |
| dividend-service/dividend-domain | 80 | 80 |  |
| dividend-service/dividend-domain/dividend-usecase | 88 | 83 | orchestration layer |
| dividend-service/dividend-domain/dividend-domain-core | 88 | 82 | domain purity generally strong |
| dividend-service/dividend-persistence-adapter | 86 | 83 | infra adapter |
| dividend-service/dividend-messaging-adapter | 86 | 83 | event adapter |
| settlement-service | 88 | 91 |  |
| settlement-service/settlement-api | 85 | 84 | delivery boundary |
| settlement-service/settlement-boot | 89 | 91 | composition root/runtime |
| settlement-service/settlement-domain | 80 | 80 |  |
| settlement-service/settlement-domain/settlement-usecase | 88 | 84 | orchestration layer |
| settlement-service/settlement-domain/settlement-domain-core | 88 | 82 | domain purity generally strong |
| settlement-service/settlement-persistence-adapter | 86 | 83 | infra adapter |
| settlement-service/settlement-messaging-adapter | 86 | 84 | event adapter |
| wallet-service | 88 | 93 |  |
| wallet-service/wallet-api | 85 | 84 | delivery boundary |
| wallet-service/wallet-boot | 89 | 91 | composition root/runtime |
| wallet-service/wallet-domain | 80 | 80 |  |
| wallet-service/wallet-domain/wallet-usecase | 88 | 85 | orchestration layer |
| wallet-service/wallet-domain/wallet-domain-core | 88 | 82 | domain purity generally strong |
| wallet-service/wallet-persistence-adapter | 86 | 83 | infra adapter |
| wallet-service/wallet-messaging-adapter | 86 | 85 | event adapter |
| event-service | 87 | 90 |  |
| event-service/event-api | 86 | 85 | delivery boundary |
| event-service/event-boot | 89 | 90 | composition root/runtime |
| event-service/event-domain | 80 | 80 |  |
| event-service/event-domain/event-usecase | 88 | 83 | orchestration layer |
| event-service/event-domain/event-domain-core | 88 | 83 | domain purity generally strong |
| event-service/event-persistence-adapter | 86 | 83 | infra adapter |
| event-service/event-messaging-adapter | 86 | 82 | event adapter |
| event-info-service | 87 | 89 |  |
| event-info-service/event-info-api | 86 | 85 | delivery boundary |
| event-info-service/event-info-boot | 88 | 88 | composition root/runtime |
| event-info-service/event-info-domain | 80 | 80 |  |
| event-info-service/event-info-domain/event-info-usecase | 88 | 84 | orchestration layer |
| event-info-service/event-info-domain/event-info-domain-core | 88 | 83 | domain purity generally strong |
| event-info-service/event-info-persistence-adapter | 86 | 83 | infra adapter |
| event-info-service/event-info-messaging-adapter | 86 | 82 | event adapter |
| orchestrator-service | 87 | 90 |  |
| orchestrator-service/orchestrator-api | 87 | 90 | delivery boundary |
| orchestrator-service/orchestrator-boot | 89 | 90 | composition root/runtime |
| orchestrator-service/orchestrator-domain | 80 | 80 |  |
| orchestrator-service/orchestrator-domain/orchestrator-domain-core | 88 | 83 | domain purity generally strong |
| orchestrator-service/orchestrator-domain/orchestrator-usecase | 88 | 84 | orchestration layer |
| orchestrator-service/orchestrator-persistence-adapter | 86 | 83 | infra adapter |
| orchestrator-service/orchestrator-messaging-adapter | 86 | 83 | event adapter |
| notification-service | 86 | 87 |  |
| notification-service/notification-api | 86 | 85 | delivery boundary |
| notification-service/notification-boot | 88 | 87 | composition root/runtime |
| notification-service/notification-domain | 80 | 80 |  |
| notification-service/notification-domain/notification-domain-core | 88 | 82 | domain purity generally strong |
| notification-service/notification-domain/notification-usecase | 88 | 82 | orchestration layer |
| notification-service/notification-persistence-adapter | 85 | 81 | infra adapter |
| notification-service/notification-messaging-adapter | 86 | 82 | event adapter |
| sale-terminal-service | 20 | 15 | scaffold placeholder |
| online-sale-service | 20 | 15 | scaffold placeholder |
| infrastructure | 86 | 87 |  |
| infrastructure/kafka | 78 | 72 |  |
| infrastructure/kafka/kafka-config-data | 84 | 84 |  |
| infrastructure/kafka/kafka-consumer | 84 | 84 |  |
| infrastructure/kafka/kafka-producer | 84 | 84 |  |
| infrastructure/kafka/kafka-model | 84 | 84 |  |
| infrastructure/outbox-framework | 88 | 86 |  |
| infrastructure/saga-framework | 88 | 86 |  |
| infrastructure/file-processing | 78 | 72 |  |
| infrastructure/notification | 78 | 72 |  |
| infrastructure/web-publisher | 78 | 72 |  |
| infrastructure/data-sync | 78 | 72 |  |
| infrastructure/logging-monitoring | 78 | 72 |  |
| docs | 87 | 90 |  |
| tests | 87 | 89 |  |
| tests/unit-tests | 86 | 88 |  |
| tests/integration-tests | 86 | 88 |  |
| tests/contract-tests | 86 | 88 |  |
| tests/performance/pool-load | 80 | 70 | narrow perf scope |
