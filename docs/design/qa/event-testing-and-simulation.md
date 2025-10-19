# Zero Project – Event Testing and Simulation Guide

## 1. Purpose
This guide describes how to **simulate, test, and validate Kafka event flows** across all Zero Project services. It ensures that producers and consumers behave as expected before deploying into production.

---

## 2. Test Objectives
- Validate **event contract adherence** (schema correctness).
- Verify **producer–consumer compatibility** across versions.
- Test **end-to-end event flow** (Wagering → Pool → Settlement → Wallet).
- Enable developers to reproduce flows locally and during CI runs.

---

## 3. Tools & Options

| Tool | Purpose |
|------|----------|
| **kafka-cli** (Confluent) | Produce/consume messages manually. |
| **rpk** (Redpanda) | Lightweight CLI for topic management & message simulation. |
| **Spring Kafka Test** | Unit/integration tests for Spring Boot microservices. |
| **Testcontainers Kafka** | Embedded broker for isolated automated tests. |
| **Postman / curl** | Trigger REST APIs that produce Kafka events. |

---

## 4. Local Broker Setup (Docker Compose)
Example configuration for a quick local Kafka cluster:

```yaml
version: '3.8'
services:
  zookeeper:
    image: confluentinc/cp-zookeeper:7.6.1
    environment:
      ZOOKEEPER_CLIENT_PORT: 2181
  kafka:
    image: confluentinc/cp-kafka:7.6.1
    ports:
      - "9092:9092"
    environment:
      KAFKA_BROKER_ID: 1
      KAFKA_ZOOKEEPER_CONNECT: zookeeper:2181
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://localhost:9092
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
```
Start the environment:
```bash
docker compose up -d
```

---

## 5. Manual Message Simulation
### Produce a message
```bash
kafka-console-producer \
  --broker-list localhost:9092 \
  --topic bet.registered <<EOF
{"event_id":"1111","bet_id":"B1001","race_id":"R1","stake_cents":5000}
EOF
```

### Consume messages
```bash
kafka-console-consumer --bootstrap-server localhost:9092 --topic bet.registered --from-beginning
```

### Using Redpanda CLI (`rpk`)
```bash
rpk topic produce bet.settled <<EOF
{"event_id":"2222","bet_id":"B1001","payout_cents":12000}
EOF
rpk topic consume bet.settled --offset oldest
```

---

## 6. Integration Tests (Spring Kafka)
Example JUnit test for a consumer:

```java
@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = {"bet.registered"})
class SettlementProjectionConsumerTest {

  @Autowired
  private KafkaTemplate<String, BetRegisteredEvent> kafkaTemplate;

  @Autowired
  private BetProjectionRepository repo;

  @Test
  void shouldConsumeBetRegisteredAndPersistProjection() {
    BetRegisteredEvent event = TestData.betRegistered("B1001");
    kafkaTemplate.send("bet.registered", event.getBetId(), event);

    await().atMost(5, TimeUnit.SECONDS)
      .until(() -> repo.findById("B1001").isPresent());
  }
}
```

---

## 7. End-to-End Test Pipeline
1. **PlaceBet** → triggers `bet.registered`.
2. **Publish RaceResult** → triggers Settlement batch job.
3. **Check BetSettled** → Settlement emits `bet.settled`.
4. **Verify Wallet** → Wallet credits funds.
5. **Validate Info Service** → receives updates.

Tools:
- `Testcontainers` Kafka broker.
- `WireMock` to mock HTTP/gRPC calls.
- Integration pipeline in CI to simulate entire flow.

---

## 8. Test Data Strategy
- Use **deterministic IDs** (betId, raceId) for traceability.
- Use **fixture generators** to produce events from YAML:
  ```bash
  python scripts/generate_events.py --race R1 --bets 100
  ```
- Validate payloads using **Protobuf reflection** against registry.

---

## 9. CI/CD Integration
### GitHub Actions
```yaml
jobs:
  integration-tests:
    runs-on: ubuntu-latest
    services:
      kafka:
        image: redpanda/redpanda:v23.1.10
        ports: [9092]
    steps:
      - uses: actions/checkout@v3
      - name: Run tests
        run: mvn verify -Pintegration
```

### Jenkinsfile
```groovy
stage('Kafka Simulation Tests') {
  steps {
    sh 'docker compose up -d kafka'
    sh 'mvn verify -Pintegration'
  }
}
```

---

## 10. Observability During Testing
- Enable consumer lag metrics (`kafka.consumer.fetch-latency-avg`).
- Stream logs with correlation IDs to verify event chain.
- Visualize flows via tools like **Kafdrop**, **Redpanda Console**, or **Lens**.

---

## 11. Advanced Simulation
- **Replay archived events** from Parquet/CSV for regression.
- **Chaos testing** using `toxiproxy` to inject broker latency.
- **Load testing** with `k6` or custom producer scripts.

---

## 12. Summary
This guide ensures that every Zero Project event—from `bet.registered` to `bet.settled`—can be validated in isolation or end-to-end.  
Automated simulations protect against contract drift, ensure consumer compatibility, and strengthen event-driven reliability.

**End of File – event-testing-and-simulation.md**

