# Zero Project – Kafka Contract Registry Integration Guide

## 1. Purpose
This guide describes how to govern Zero Project's Kafka event contracts with a registry-compatible workflow for validation, versioning, and compatibility enforcement.

Kafka contracts are JSON-first and documented under [`docs/contracts/events/`](../../contracts/events/). Protobuf is not the canonical Kafka contract source.

Supported registries:
- **Confluent Schema Registry**
- **Redpanda Schema Registry**
- **Apicurio Registry (Open Source)**

---

## 2. Objectives
1. Guarantee compatibility across published Kafka contracts.
2. Prevent breaking changes to active JSON event payloads and envelopes.
3. Automate contract validation via CI/CD pipelines.

---

## 3. Directory Structure
Canonical Kafka contracts live under `docs/contracts/events/`.

```bash
docs/contracts/events/
 ├── event-catalog.yaml
 ├── event-envelope.yaml
 ├── bet-placed.yaml
 ├── bet-registered.yaml
 ├── dividend-declared.yaml
 └── ...
```

Each YAML file defines one Kafka payload contract. The catalog maps event names, topics, lifecycle, ownership, and compatibility rules.

---

## 4. Local Development Validation
Use the repo contract tests and docs verifier to lint and check contract completeness.

### Example Commands
```bash
./tools/verify-docs.sh
mvn -pl tests/contract-tests test
```

### IDE Integration
- IntelliJ / VS Code YAML support is sufficient for the contract docs.
- Configure pre-commit hooks to run `./tools/verify-docs.sh`.

---

## 5. Schema Registry Setup
If a registry is used, register JSON Schema or equivalent artifacts derived from the canonical YAML contracts.

### Confluent Schema Registry
1. Use JSON Schema serializers or an equivalent contract registration flow:
   ```properties
   key.serializer=org.apache.kafka.common.serialization.StringSerializer
   value.serializer=org.springframework.kafka.support.serializer.JsonSerializer
   schema.registry.url=http://schema-registry:8081
   ```
2. Topic schema auto-registration:
   ```properties
   auto.register.schemas=true
   use.latest.version=true
   ```
3. Validate compatibility (BACKWARD or FULL):
   ```bash
   curl -X PUT -H "Content-Type: application/vnd.schemaregistry.v1+json" \
     --data '{"compatibility": "BACKWARD"}' \
     http://schema-registry:8081/config
   ```

### Redpanda Schema Registry
- Native support via HTTP endpoint `/subjects`.
- Register derived JSON Schema artifacts or registry-compatible JSON contract documents:
   ```bash
   rpk registry schema register build/contracts/events/bet-registered.json \
     --subject zero.pool.evt.v1-value
   ```

### Apicurio Registry
- Deploy container:
  ```bash
  docker run -d -p 8080:8080 --name apicurio apicurio/apicurio-registry-mem:latest
  ```
- Register schema:
  ```bash
  curl -X POST http://localhost:8080/apis/registry/v2/groups/zero/events \
    -H 'Content-Type: application/json' \
    --data-binary @build/contracts/events/bet-registered.json
  ```

---

## 6. CI/CD Integration
Add a **Contract Validation Stage** to your build pipeline:

### Example (GitHub Actions)
```yaml
jobs:
  validate-kafka-contracts:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      - name: Verify docs and contract coverage
        run: ./tools/verify-docs.sh
      - name: Run contract tests
        run: mvn -pl tests/contract-tests test
      - name: Register derived JSON schemas
        run: ./scripts/register-json-event-contracts.sh
```

### Example (Jenkins Pipeline)
```groovy
stage('Validate Kafka Contracts') {
  steps {
    sh './tools/verify-docs.sh'
    sh 'mvn -pl tests/contract-tests test'
  }
}
stage('Publish Contract Artifacts') {
  steps {
    sh './scripts/register-json-event-contracts.sh'
  }
}
```

---

## 7. Schema Naming Convention
| Event | Subject Name | Versioning |
|--------|---------------|-------------|
| `bet-registered` | `zero.pool.evt.v1-value` | v1, v2, ... |
| `settlement-completed` | `zero.settlement.evt.v1-value` | v1, v2, ... |
| `wallet-credited` | `zero.wallet.evt.v1-value` | v1, v2, ... |
| `race-result-published` | `zero.event.evt.v1-value` | v1, v2, ... |

---

## 8. Compatibility Levels
| Level | Description |
|--------|-------------|
| NONE | No checks (use only for dev). |
| BACKWARD | New schema can read old data. |
| FORWARD | Old schema can read new data. |
| FULL | Both directions (recommended for production). |

---

## 9. Automation Recommendations
- Automate JSON contract registration post-build if a registry is used.
- Add contract diff in pull requests.
- Enforce compatibility via CI gate.
- Maintain canonical contracts in [`docs/contracts/events/`](../../contracts/events/).

---

## 10. Future Enhancements
- Add registry health checks to observability when a registry is introduced.
- Implement automated rollback on incompatible contract detection.
- Generate JSON Schema artifacts from the YAML contract set when needed.

**End of File – schema-registry-integration.md**
