# Pool Registration Benchmark

This module provides a lightweight JMH harness for stressing the pool-registration path.
It wires the `PoolRegistrationCoordinator` with in-memory adapters so we can measure how many bet registrations per second can be ingested without Kafka or the database.

## Running

```bash
mvn -pl tests/performance/pool-load clean package
java -jar tests/performance/pool-load/target/pool-load-*-benchmarks.jar
```

Use JMH options (`-wi` warmups, `-i` iterations, `-t` threads, etc.) to model different traffic patterns, for example:

```bash
java -jar tests/performance/pool-load/target/pool-load-*-benchmarks.jar \
  PoolRegistrationCoordinatorBenchmark.registerBet \
  -wi 3 -i 5 -t 8 -f 1
```

## Extending

* Adjust the in-memory adapters to model persistence latency or locking.
* Duplicate the `registerBet` benchmark and tweak selection mix/unit stakes to mirror WIN/PLACE vs exotic workloads.
* Feed results into CI (e.g., fail if ops/sec dips below an agreed threshold). νέο
