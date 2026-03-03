# UC-006 Query Event Info

This use case describes how retail terminals, web clients, and mobile applications query live race and pool information from the **Event Info Service**, which aggregates data from Event, Pool, and Settlement Services. It supports real-time display of race statuses, pool totals, results, and dividends.

---

## Primary Actors
- **Customer / Bettor** – Requests live race information.
- **Sale Terminal / Web Client** – Queries Event Info API to display data.
- **Event Info Service** – Provides aggregated and cached race, pool, and result data.
- **Event Service** – Source of truth for race schedule and lifecycle.
- **Bet Pool Service** – Supplies pool totals and lock statuses.
- **Settlement Service** – Provides declared dividends and payout information.

---

## Pre-Conditions
1. Event Info Service is synchronized with Event, Pool, and Settlement data.
2. Race and pool data are available and cached for low-latency retrieval.
3. Communication channels (REST/gRPC or WebSocket) are operational.

---

## Main Flow
1. **Initiate Query**  
   Customer or terminal requests race or pool data through `/event-info` API endpoint.

2. **Retrieve Race and Pool Data**  
   Event Info Service retrieves or serves cached data from Event and Pool Services including race schedule, status, and pool totals.

3. **Retrieve Result and Dividend Data**  
   If race is `RESULTED` or `SETTLED`, Event Info Service aggregates declared dividends and payout info from Settlement Service.

4. **Format Aggregated Response**  
   Event Info Service compiles unified response:
   ```json
   {
     "raceId": "R12",
     "status": "RESULTED",
     "pools": [
       {"type": "WIN", "total": 123456, "dividend": 12.0},
       {"type": "PLACE", "total": 98765, "dividend": 4.5}
     ],
     "results": [1, 7, 3, 5]
   }
   ```

5. **Return Data to Client**  
   Event Info Service returns JSON payload or pushes updates via WebSocket stream for real-time display.

6. **Refresh / Sync**  
   Client applications periodically refresh or subscribe for incremental updates (Kafka-to-WebSocket bridge).

---

## Alternative / Exception Flows
- **Cache Miss** – Event Info fetches data on-demand from Event and Pool Services.
- **Stale Data** – Event Info triggers background resync job.
- **Network Timeout** – Client retries or falls back to previous cache snapshot.

---

## Post-Conditions
1. Bettor receives up-to-date race, pool, and result information.
2. Event Info cache refreshed if data was stale.
3. Event Info metrics updated for query volume and latency.

---

## References
- [`event-info.yaml`](../../../schemas/events/event-info.yaml)
- [`EVENT-SCHEMA.md`](../../../architecture/event-schema.md)
- [`RACE-LIFECYCLE.md`](../race_lifecycle.md)
- [`POOL-LIFECYCLE.md`](./pool_lifecycle.md)
- [`UC-WorkflowOverview.md`](../../events/flows/uc_workflow_overview.md)
- [`query-event-info-sequence.puml`](../../diagrams/services/query-event-info-sequence.puml)
