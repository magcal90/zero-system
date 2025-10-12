# Settlement Scaling (Kafka-Parallelized)

Partition settlement work by `poolId` (topic: settlement.work).

Workers:
- N workers, each consumes partitions and streams bets via paged API.
- Use bitmask evaluation; batch `BetSettled` emits (e.g., 500 per batch).

Targets:
- Quartet ~50k bets/pool < 60s with 4 workers/partition.
- Win/Place ~500k bets/race < 120s with 8 workers total.

Backpressure & Recovery:
- Autoscale consumers; persist checkpoints; on failure, rebalance.

SLOs:
- DividendDeclared < 30s; 99% BetSettled < 2m after DividendDeclared; Wallet credit < 30s after BetSettled.
