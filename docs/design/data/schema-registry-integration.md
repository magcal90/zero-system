# Zero Project – Schema Registry Integration Guide

## 1. Purpose
This guide describes how to integrate Zero Project’s Kafka event schemas (Protobuf) with a **Schema Registry** for validation, versioning, and compatibility enforcement.

Supported registries:
- **Confluent Schema Registry**
- **Redpanda Schema Registry**
- **Apicurio Registry (Open Source)**

---

## 2. Objectives
1. Guarantee schema compatibility across deployments.
2. Prevent breaking changes to published event contracts.
3. Automate schema registration via CI/CD pipelines.

---

## 3. Directory Structure
All Protobuf schemas live in `common-proto/events/`.

```bash
common-proto/
 └── events/
     ├── base_event.proto
     ├── bet_registered_event.proto
     ├── bet_settled_event.proto
     ├── wallet_credit_completed_event.proto
     └── ...
```

Each file defines one message extending `BaseEvent`.

---

## 4. Local Development Validation
Use **buf** or **protoc-gen-validate** to lint and check backward compatibility.

### Example Commands
```bash
# Lint all .proto files
buf lint

# Check breaking changes against last release
buf breaking --against .git#branch=main
```

### IDE Integration
- IntelliJ / VS Code plugin: `buf` and `protobuf` support.
- Configure pre-commit hook to run `buf lint`.

---

## 5. Schema Registry Setup

### Confluent Schema Registry
1. Enable Protobuf serializer in producer config:
   ```properties
   key.serializer=io.confluent.kafka.serializers.protobuf.KafkaProtobufSerializer
   value.serializer=io.confluent.kafka.serializers.protobuf.KafkaProtobufSerializer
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
- Use `rpk` CLI:
   ```bash
   rpk registry schema register bet_registered_event_v1.proto \
     --subject bet.registered-value
   ```

### Apicurio Registry
- Deploy container:
  ```bash
  docker run -d -p 8080:8080 --name apicurio apicurio/apicurio-registry-mem:latest
  ```
- Register schema:
  ```bash
  curl -X POST http://localhost:8080/apis/registry/v2/groups/zero/events -H 'Content-Type: application/x-protobuf' --data-binary @bet_registered_event.proto
  ```

---

## 6. CI/CD Integration
Add a **Schema Validation Stage** to your build pipeline:

### Example (GitHub Actions)
```yaml
jobs:
  validate-schema:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      - name: Setup buf
        uses: bufbuild/buf-setup-action@v1
      - name: Validate Protobuf schemas
        run: buf lint && buf breaking --against .git#branch=main
      - name: Register schemas to Registry
        run: |
          for f in common-proto/events/*.proto; do
            curl -X POST http://schema-registry:8081/subjects/$(basename $f)-value/versions \
              -H 'Content-Type: application/vnd.schemaregistry.v1+json' \
              -d @${f}
          done
```

### Example (Jenkins Pipeline)
```groovy
stage('Validate Schemas') {
  steps {
    sh 'buf lint'
    sh 'buf breaking --against .git#branch=main'
  }
}
stage('Publish Schemas') {
  steps {
    sh './scripts/register-schemas.sh'
  }
}
```

---

## 7. Schema Naming Convention
| Event | Subject Name | Versioning |
|--------|---------------|-------------|
| BetRegisteredEvent | `bet.registered-value` | v1, v2, ... |
| BetSettledEvent | `bet.settled-value` | v1, v2, ... |
| WalletCreditCompletedEvent | `wallet.credit.completed-value` | v1, v2, ... |
| RaceResultPublishedEvent | `race.result-value` | v1, v2, ... |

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
- Automate schema registration post-build.
- Add schema diff in pull requests.
- Enforce compatibility via CI gate.
- Maintain schema documentation in `/docs/system/kafka-topics-schema.md`.

---

## 10. Future Enhancements
- Add Schema Registry health checks to Observability.
- Implement automated rollback on incompatible schema detection.
- Generate Type-safe stubs for all consumers.

**End of File – schema-registry-integration.md**

