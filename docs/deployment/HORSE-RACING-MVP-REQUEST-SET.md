# Horse Racing MVP Request Set

## Purpose
This document is the request payload pack for the bounded horse-racing MVP demo.

Use it when you want a Postman-equivalent request set without creating a collection file first.

The canonical runnable scripts remain:

- `scripts/run_mvp_showcase_products.sh`
- `scripts/run_mvp_negative_paths.sh`

This request set is for operator-led demo walkthroughs and manual validation.

## Preconditions
- Docker stack started
- `event-service`, `wallet-service`, `wagering-service`, `pool-service`, `dividend-service`, `settlement-service` healthy
- Kafka Connect reachable
- active outbox connectors `RUNNING`
- wallet rows seeded for the demo accounts

Example local URLs:

- `event-service`: `http://localhost:8081`
- `wagering-service`: `http://localhost:8082`
- `pool-service`: `http://localhost:8083`
- `dividend-service`: local mapped compose port
- `settlement-service`: local mapped compose port
- `wallet-service`: local mapped compose port

## Canonical IDs
Generate one `raceId`, one `meetingId`, and one pool per showcased product.

Example variables:

```text
RACE_ID=<uuid>
MEETING_ID=<uuid>
WIN_POOL_ID=<uuid>
PLA_POOL_ID=<uuid>
FCT_POOL_ID=<uuid>
PFT_POOL_ID=<uuid>
TCE_POOL_ID=<uuid>
TRO_POOL_ID=<uuid>
QTT_POOL_ID=<uuid>
```

Representative runner result for the worked payout set:

```text
1st=4
2nd=7
3rd=2
4th=9
```

## 1. Create Race

`POST /api/v1/races`

```json
{
  "raceId": "{{RACE_ID}}",
  "meetingId": "{{MEETING_ID}}",
  "raceNumber": 1,
  "scheduledStartTime": "2026-03-14T10:00:00Z",
  "status": "DRAFT"
}
```

## 2. Open Race

`POST /api/v1/races/{{RACE_ID}}/open`

```json
{
  "occurredAt": "2026-03-14T09:45:00Z"
}
```

## 3. Create Pools

Repeat `POST /api/v1/pools` for each product.

### WIN

```json
{
  "poolId": "{{WIN_POOL_ID}}",
  "raceId": "{{RACE_ID}}",
  "poolType": "WIN",
  "commissionRate": 0.17,
  "minimumStake": 1.0,
  "currency": "HKD"
}
```

### PLA

```json
{
  "poolId": "{{PLA_POOL_ID}}",
  "raceId": "{{RACE_ID}}",
  "poolType": "PLACE",
  "commissionRate": 0.17,
  "minimumStake": 1.0,
  "currency": "HKD"
}
```

### FCT

```json
{
  "poolId": "{{FCT_POOL_ID}}",
  "raceId": "{{RACE_ID}}",
  "poolType": "FORECAST",
  "commissionRate": 0.17,
  "minimumStake": 2.0,
  "currency": "HKD"
}
```

### PFT

```json
{
  "poolId": "{{PFT_POOL_ID}}",
  "raceId": "{{RACE_ID}}",
  "poolType": "PLACE_FORECAST",
  "commissionRate": 0.17,
  "minimumStake": 2.0,
  "currency": "HKD"
}
```

### TCE

```json
{
  "poolId": "{{TCE_POOL_ID}}",
  "raceId": "{{RACE_ID}}",
  "poolType": "TIERCE",
  "commissionRate": 0.17,
  "minimumStake": 2.0,
  "currency": "HKD"
}
```

### TRO

```json
{
  "poolId": "{{TRO_POOL_ID}}",
  "raceId": "{{RACE_ID}}",
  "poolType": "TRIO",
  "commissionRate": 0.17,
  "minimumStake": 2.0,
  "currency": "HKD"
}
```

### QTT

```json
{
  "poolId": "{{QTT_POOL_ID}}",
  "raceId": "{{RACE_ID}}",
  "poolType": "QUARTET",
  "commissionRate": 0.17,
  "minimumStake": 2.0,
  "currency": "HKD"
}
```

## 4. Activate Pools

`PATCH /api/v1/pools/{{POOL_ID}}/status`

```json
{
  "status": "ACTIVE"
}
```

Run that once per pool.

## 5. Place Showcase Tickets

`POST /api/v1/wagering/tickets`

One winning and one losing ticket per product is sufficient for the demo.

### WIN winner

```json
{
  "requestId": "req-win-1",
  "ticketId": "ticket-win-1",
  "accountId": "acct-demo-1",
  "currency": "HKD",
  "channel": "INTERNET",
  "bets": [
    {
      "betId": "bet-win-1",
      "poolId": "{{WIN_POOL_ID}}",
      "poolType": "WIN",
      "unitStake": 2.0,
      "totalStake": 10.0,
      "selection": {
        "poolType": "WIN",
        "selectionFormat": "SIMPLE",
        "lineCount": 1,
        "placeMasks": [8],
        "metadata": {
          "selectionKey": "4",
          "combination": "4",
          "runner": "4"
        }
      }
    }
  ]
}
```

### PLA winner

```json
{
  "requestId": "req-pla-1",
  "ticketId": "ticket-pla-1",
  "accountId": "acct-demo-1",
  "currency": "HKD",
  "channel": "INTERNET",
  "bets": [
    {
      "betId": "bet-pla-1",
      "poolId": "{{PLA_POOL_ID}}",
      "poolType": "PLACE",
      "unitStake": 2.0,
      "totalStake": 10.0,
      "selection": {
        "poolType": "PLACE",
        "selectionFormat": "SIMPLE",
        "lineCount": 1,
        "placeMasks": [2],
        "metadata": {
          "selectionKey": "2",
          "combination": "2",
          "runner": "2"
        }
      }
    }
  ]
}
```

### FCT winner

```json
{
  "requestId": "req-fct-1",
  "ticketId": "ticket-fct-1",
  "accountId": "acct-demo-1",
  "currency": "HKD",
  "channel": "INTERNET",
  "bets": [
    {
      "betId": "bet-fct-1",
      "poolId": "{{FCT_POOL_ID}}",
      "poolType": "FORECAST",
      "unitStake": 2.0,
      "totalStake": 4.0,
      "selection": {
        "poolType": "FORECAST",
        "selectionFormat": "SIMPLE",
        "lineCount": 1,
        "placeMasks": [8, 64],
        "metadata": {
          "selectionKey": "4-7",
          "combination": "4-7"
        }
      }
    }
  ]
}
```

### PFT winner

```json
{
  "requestId": "req-pft-1",
  "ticketId": "ticket-pft-1",
  "accountId": "acct-demo-1",
  "currency": "HKD",
  "channel": "INTERNET",
  "bets": [
    {
      "betId": "bet-pft-1",
      "poolId": "{{PFT_POOL_ID}}",
      "poolType": "PLACE_FORECAST",
      "unitStake": 2.0,
      "totalStake": 2.0,
      "selection": {
        "poolType": "PLACE_FORECAST",
        "selectionFormat": "SIMPLE",
        "lineCount": 1,
        "placeMasks": [74],
        "metadata": {
          "selectionKey": "2-7",
          "combination": "2-7"
        }
      }
    }
  ]
}
```

### TCE winner

```json
{
  "requestId": "req-tce-1",
  "ticketId": "ticket-tce-1",
  "accountId": "acct-demo-1",
  "currency": "HKD",
  "channel": "INTERNET",
  "bets": [
    {
      "betId": "bet-tce-1",
      "poolId": "{{TCE_POOL_ID}}",
      "poolType": "TIERCE",
      "unitStake": 2.0,
      "totalStake": 2.0,
      "selection": {
        "poolType": "TIERCE",
        "selectionFormat": "SIMPLE",
        "lineCount": 1,
        "placeMasks": [8, 64, 2],
        "metadata": {
          "selectionKey": "4-7-2",
          "combination": "4-7-2"
        }
      }
    }
  ]
}
```

### TRO winner

```json
{
  "requestId": "req-tro-1",
  "ticketId": "ticket-tro-1",
  "accountId": "acct-demo-1",
  "currency": "HKD",
  "channel": "INTERNET",
  "bets": [
    {
      "betId": "bet-tro-1",
      "poolId": "{{TRO_POOL_ID}}",
      "poolType": "TRIO",
      "unitStake": 2.0,
      "totalStake": 4.0,
      "selection": {
        "poolType": "TRIO",
        "selectionFormat": "SIMPLE",
        "lineCount": 1,
        "placeMasks": [74],
        "metadata": {
          "selectionKey": "2-4-7",
          "combination": "2-4-7"
        }
      }
    }
  ]
}
```

### QTT winner

```json
{
  "requestId": "req-qtt-1",
  "ticketId": "ticket-qtt-1",
  "accountId": "acct-demo-1",
  "currency": "HKD",
  "channel": "INTERNET",
  "bets": [
    {
      "betId": "bet-qtt-1",
      "poolId": "{{QTT_POOL_ID}}",
      "poolType": "QUARTET",
      "unitStake": 2.0,
      "totalStake": 2.0,
      "selection": {
        "poolType": "QUARTET",
        "selectionFormat": "SIMPLE",
        "lineCount": 1,
        "placeMasks": [8, 64, 2, 256],
        "metadata": {
          "selectionKey": "4-7-2-9",
          "combination": "4-7-2-9"
        }
      }
    }
  ]
}
```

## 6. Close Race

`POST /api/v1/races/{{RACE_ID}}/close`

```json
{
  "occurredAt": "2026-03-14T10:05:00Z"
}
```

## 7. Publish Result

`POST /api/v1/races/{{RACE_ID}}/result`

```json
{
  "occurredAt": "2026-03-14T10:06:00Z",
  "results": [
    { "runnerNumber": 4, "finishingPosition": 1 },
    { "runnerNumber": 7, "finishingPosition": 2 },
    { "runnerNumber": 2, "finishingPosition": 3 },
    { "runnerNumber": 9, "finishingPosition": 4 }
  ]
}
```

## 8. Verification Queries

Use these after placement and settlement:

- `GET /api/v1/wagering/tickets/{{ticketId}}`
- `GET /api/v1/wallets/{{walletId}}`
- `GET /api/v1/wallets/{{walletId}}/transactions`
- `GET /api/v1/pools/{{poolId}}`
- `GET /api/v1/settlements/pools/{{poolId}}`

## Notes For Cloud Demo
- Use the same request bodies unchanged.
- Replace `localhost` ports with the ingress or load balancer addresses for each service.
- If demo time is limited, pre-seed wallets and pre-create the race plus pools, then start the walkthrough at ticket placement.
