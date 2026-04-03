# Module Renaming

This document records the repo-wide module taxonomy rename.

## Rules Applied

- `*-application` -> `*-api`
- `*-domain/*-application-service` -> `*-usecase`
- `*-dataaccess` -> `*-persistence-adapter`
- `*-messaging` -> `*-messaging-adapter`
- keep `*-boot`
- keep `*-domain-core`

## Service Module Mapping

- `pool-application` -> `pool-api`
- `pool-domain/pool-application-service` -> `pool-domain/pool-usecase`
- `pool-dataaccess` -> `pool-persistence-adapter`
- `pool-messaging` -> `pool-messaging-adapter`
- `wagering-application` -> `wagering-api`
- `wagering-domain/wagering-application-service` -> `wagering-domain/wagering-usecase`
- `wagering-dataaccess` -> `wagering-persistence-adapter`
- `wagering-messaging` -> `wagering-messaging-adapter`
- `dividend-application` -> `dividend-api`
- `dividend-domain/dividend-application-service` -> `dividend-domain/dividend-usecase`
- `dividend-dataaccess` -> `dividend-persistence-adapter`
- `dividend-messaging` -> `dividend-messaging-adapter`
- `settlement-application` -> `settlement-api`
- `settlement-domain/settlement-application-service` -> `settlement-domain/settlement-usecase`
- `settlement-dataaccess` -> `settlement-persistence-adapter`
- `settlement-messaging` -> `settlement-messaging-adapter`
- `wallet-application` -> `wallet-api`
- `wallet-domain/wallet-application-service` -> `wallet-domain/wallet-usecase`
- `wallet-dataaccess` -> `wallet-persistence-adapter`
- `wallet-messaging` -> `wallet-messaging-adapter`
- `event-application` -> `event-api`
- `event-domain/event-application-service` -> `event-domain/event-usecase`
- `event-dataaccess` -> `event-persistence-adapter`
- `event-messaging` -> `event-messaging-adapter`
- `event-info-application` -> `event-info-api`
- `event-info-domain/event-info-application-service` -> `event-info-domain/event-info-usecase`
- `event-info-dataaccess` -> `event-info-persistence-adapter`
- `event-info-messaging` -> `event-info-messaging-adapter`
- `orchestrator-application` -> `orchestrator-api`
- `orchestrator-domain/orchestrator-application-service` -> `orchestrator-domain/orchestrator-usecase`
- `orchestrator-dataaccess` -> `orchestrator-persistence-adapter`
- `orchestrator-messaging` -> `orchestrator-messaging-adapter`
- `notification-application` -> `notification-api`
- `notification-domain/notification-application-service` -> `notification-domain/notification-usecase`
- `notification-dataaccess` -> `notification-persistence-adapter`
- `notification-messaging` -> `notification-messaging-adapter`

## Shared Module Mapping

- `common-application` -> `common-api`
- `common-dataaccess` -> `common-persistence-adapter`

## Scope Updated

The rename was propagated through:

- Maven module declarations and dependency artifact references
- Enforcer and architecture-enforcement gate scripts
- ArchUnit tests and architecture package maps
- CI workflows and service scripts
- docs and PlantUML labels

## Notes

- Java package names were not globally renamed; only module/artifact/path taxonomy was realigned.
- Historical notes in baselines/plans may still mention previous names as historical context.
