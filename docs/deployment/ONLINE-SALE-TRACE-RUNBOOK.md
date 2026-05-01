# Online-Sale Trace Runbook

## Goal
Trace one online-sale bet end-to-end using a single identity key.

Primary key:
- `requestId` (also used as `correlationId` for online-sale flow)

Automated smoke (when services are running):
```bash
./scripts/run_online_sale_trace_smoke.sh
```

If host localhost port access is restricted, run the smoke inside compose network:
```bash
ONLINE_SALE_TRACE_USE_COMPOSE_EXEC=true ./scripts/run_online_sale_trace_smoke.sh
```

Optional strict downstream requirement (fail if wagering/settlement do not converge within retry window):
```bash
ONLINE_SALE_TRACE_REQUIRE_DOWNSTREAM=true \
ONLINE_SALE_TRACE_MAX_RETRIES=10 \
ONLINE_SALE_TRACE_RETRY_SLEEP_SEC=2 \
./scripts/run_online_sale_trace_smoke.sh
```

## 1) Submit Online Sale Bet
```bash
curl -sS -X POST "http://localhost:8091/api/v1/online-sales/bets" \
  -H "Content-Type: application/json" \
  -H "X-Request-Id: sale-demo-req-001" \
  -d '{
    "customerId":"acct-demo-1",
    "meetingId":"SHA-TIN-2026-04-23",
    "raceNo":3,
    "betType":"WIN",
    "amount":120.50,
    "currency":"HKD",
    "selections":[7]
  }'
```

Expected:
- response contains `saleId`, `requestId`, `correlationId`
- `requestId == correlationId == sale-demo-req-001`

## 2) Verify Channel Trace
```bash
curl -sS "http://localhost:8091/api/v1/online-sales/traces/sale-demo-req-001"
```

Expected:
- returns the same online-sale receipt (same `saleId`, `requestId`, `correlationId`)

## 3) Verify Wagering Trace
```bash
curl -sS "http://localhost:8081/api/v1/wagering/tickets?requestId=sale-demo-req-001"
```

Expected:
- ticket exists
- ticket carries matching `requestId` / `correlationId`

## 4) Verify Settlement Trace
Option A: by bet id (from wagering ticket)
```bash
curl -sS "http://localhost:8084/api/v1/settlements/bets/{betId}"
```

Option B: by correlation id
```bash
curl -sS "http://localhost:8084/api/v1/settlements/correlations/sale-demo-req-001"
```

Option C: by request id alias
```bash
curl -sS "http://localhost:8084/api/v1/settlements/requests/sale-demo-req-001"
```

Expected:
- settlement view present
- correlation-based query resolves the same settlement chain.

## Notes
- `run_online_sale_trace_smoke.sh` is strict for online-sale identity propagation (`requestId` and `correlationId`), but allows wagering/settlement trace to be temporarily `PENDING` while downstream async processing catches up.
- The smoke output (`/tmp/online-sale-trace-smoke.json`) includes bounded convergence metadata:
  - `wageringTraceConverged`, `wageringTraceAttempts`, `wageringTraceElapsedSeconds`
  - `settlementRequestTraceConverged`, `settlementRequestTraceAttempts`, `settlementRequestTraceElapsedSeconds`
  - `downstreamRequirement` (`OPTIONAL`, `PASSED`, `FAILED`)
- If settlement is asynchronous, poll step 4 with retry.
- For legacy online-sale events missing `requestId`, wagering falls back to `saleId` as request/correlation identity.
