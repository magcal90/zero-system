# ARC-COMP Progress

## Status
All planned ARC-COMP slices `001` to `012` are now executed in-repo.

## Slice Outcomes
- ARC-COMP-001: placeholder service scope cleanup (`sale-terminal` deferred, `online-sale` active scope)
- ARC-COMP-002: removed cross-service `wallet-usecase` test dependency from `wagering-usecase`
- ARC-COMP-003: domain invariant test depth uplift (`wallet-domain-core`)
- ARC-COMP-004: persistence adapter contract test uplift (`wagering/pool/settlement/wallet`)
- ARC-COMP-005: messaging resiliency coverage uplift (`wallet` out-of-scope event handling)
- ARC-COMP-006: event compatibility policy documented and linked
- ARC-COMP-007: OpenAPI parity guard coverage revalidated
- ARC-COMP-008: boot/readiness negative-path checks documented and linked
- ARC-COMP-009: API thinness reviewed for event/orchestrator/notification APIs
- ARC-COMP-010: performance baseline pack documented and tied to evidence scripts
- ARC-COMP-011: alert/SLO ownership map published and linked
- ARC-COMP-012: type-aware module rescoring artifact published

## Verification Run (this batch)
- `./scripts/run_architecture_enforcement_gate.sh` -> PASS
- `./scripts/verify-docs.sh HEAD~1` -> PASS
- `mvn -q -Dmaven.repo.local=/tmp/zero-system-m2 -Pstatic-analysis -DskipTests -Dzero.static.analysis.failOnViolation=true verify` -> PASS
- `mvn -q -Dmaven.repo.local=/tmp/zero-system-m2 -pl wagering-service -am test-compile -DskipITs -DskipIntegrationTests` -> PASS
- `mvn -q -Dmaven.repo.local=/tmp/zero-system-m2 -pl wagering-service/wagering-domain/wagering-domain-core,wallet-service/wallet-domain/wallet-domain-core,pool-service/pool-domain/pool-domain-core,settlement-service/settlement-domain/settlement-domain-core -am test` -> PASS
- `mvn -q -Dmaven.repo.local=/tmp/zero-system-m2 -pl wallet-service/wallet-persistence-adapter -am test -DskipITs` -> PASS
- `mvn -q -Dmaven.repo.local=/tmp/zero-system-m2 -pl wagering-service/wagering-domain/wagering-usecase,wallet-service/wallet-domain/wallet-domain-core,wallet-service/wallet-persistence-adapter,wallet-service/wallet-messaging-adapter -am test -DskipITs` -> PASS

## Notes
- Some persistence-adapter suites in other modules attempt Testcontainers discovery in this environment; wallet persistence contract verification was run with H2-backed `DataJpaTest` coverage to keep this batch deterministic.
