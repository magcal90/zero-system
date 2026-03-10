# INT-001 Minimum Bootstrap

## Scope
This bootstrap covers only the INT-001 minimum stack:
- `event-service`
- `wallet-service`
- `wagering-service`
- `pool-service`
- `dividend-service`
- `settlement-service`
- `postgres`
- `kafka`

Out of scope for this slice:
- `event-info-service`
- `orchestrator-service`
- `notification-service`
- rectification test paths

## Startup Order
1. `postgres`
2. `kafka`
3. create canonical topics (idempotent)
4. `event-service`
5. `pool-service`
6. `wallet-service`
7. `wagering-service`
8. `dividend-service`
9. `settlement-service`

## One-command Happy Path
Run:

```bash
./scripts/run_int001_happy_path.sh
```

What the script does:
1. Starts infra and service subset with `docker compose`.
2. Creates required canonical Kafka topics (idempotent).
3. Waits for service health endpoints.
4. Seeds one wallet account directly in `wallet_service` DB.
5. Creates and opens one race.
6. Creates and activates one pool.
7. Places one remote/account-wallet bet.
8. Closes race and publishes result.
9. Waits for settlement projection.
10. Verifies wallet shows both debit and credit transactions.

Artifacts produced:
- `/tmp/int001-wallet.json`
- `/tmp/int001-settlement.json`

## Troubleshooting
- If service health checks timeout, run:
  - `docker compose logs <service-name> --tail=200`
- If wallet debit/credit is missing:
  - inspect `wallet-service`, `wagering-service`, `pool-service`, `dividend-service`, and `settlement-service` logs.
- If re-running with the same IDs causes conflicts:
  - remove containers + volumes (`docker compose down -v`) and rerun.
