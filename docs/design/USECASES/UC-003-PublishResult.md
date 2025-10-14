# UC-003 Publish Race Result

This use case describes how the **official race results** are published by the **Event Service**, leading to the calculation of dividends and eventual settlement of bets. The process begins once the race outcome is confirmed by the racing authority or imported from an external results feed.

---

## Primary Actors
- **Race Operator** – Inputs or verifies the official results for each race.
- **Event Service** – System of record that updates the race and pool results, and publishes the `RaceResultPublished` event.
- **Settlement Service** – Consumes race results, computes dividends, and initiates bet-level settlement.
- **Event Info Service** – Updates all customer-facing displays with results, dividends, and payout information.
- **Bet Pool Service** – Consumes the event to mark pools as `Resulted` and forwards dividend computation requests.

---

## Pre-Conditions
1. Race status is `CLOSED`.
2. All pools for the race are `LOCKED`.
3. Official results are available from the racing authority or trusted data feed.
4. Event Service is synchronized with the latest race identifiers and pool mappings.

---

## Main Flow
1. **Receive Official Results**  
   Race Operator enters or confirms results manually, or the Event Service imports results via feed integration (e.g. SFTP, API, or file processing service).

2. **Validate Results Data**  
   Event Service validates finishing order, scratched runners, and timing consistency. Invalid or incomplete results trigger a hold for manual review.

3. **Update Race Status**  
   Race record is updated from `CLOSED` to `RESULTED`.

4. **Publish RaceResultPublished Event**  
   Event Service publishes `event.race.result.published` containing:
   - `raceId`, `meetingId`, finishing order, dead-heats, scratched runners.
   - Result timestamp and source metadata.

5. **Downstream Reaction – Settlement Service**  
   Settlement Service consumes `RaceResultPublished`, retrieves pool totals, and computes dividends using tote formulas and commission rules.  
   It then emits `dividend.declared` and `pool.resulted` events per pool.

6. **Downstream Reaction – Bet Pool Service**  
   Bet Pool Service updates all relevant pools to `RESULTED`, storing declared dividend information.

7. **Downstream Reaction – Event Info Service**  
   Event Info Service updates public-facing APIs and web displays with the official results and declared dividends.

8. **Auditing and Archival**  
   All published results and dividends are written to the audit log for traceability and regulatory compliance.

---

## Alternative / Exception Flows
- **Invalid Result Feed** – Event Service holds results for manual confirmation and logs a validation alert.
- **Dividend Calculation Error** – Settlement Service retries computation or flags the pool for manual recalculation.
- **Late Result Publication** – If results arrive late, downstream systems reconcile when the event is replayed from Kafka offsets.
- **Data Inconsistency** – If pool totals and race runners mismatch, Event Service issues a `RaceResultHold` event until corrected.

---

## Post-Conditions
1. Race status = `RESULTED` across Event, Pool, and Settlement services.
2. Dividends are declared and published for all pools.
3. Race and pool data ready for settlement and payout.
4. Race results stored in audit trail for compliance.

---

## References
- [`race.yaml`](../../schemas/events/race.yaml) – Race schema with results structure.  
- [`pool.yaml`](../../schemas/events/pool.yaml) – Pool schema and dividend attributes.  
- [`EVENT-SCHEMA.md`](../../architecture/event-schema.md) – Definition of `event.race.result.published` and `dividend.declared`.  
- [`RACE-LIFECYCLE.md`](../RULES/race-lifecycle.md) – Race lifecycle and transition from `Closed` → `Resulted`.  
- [`POOL-LIFECYCLE.md`](../RULES/pool-lifecycle.md) – Pool lifecycle and dividend declaration.  
- [`UC-002-CloseRace.md`](../USECASES/UC-002-CloseRace.md) – Upstream use case leading to race closure.  
- [`publish-race-result-sequence.puml`](../DIAGRAMS/publish-race-result-sequence.puml) – Sequence diagram showing inter-service flow.