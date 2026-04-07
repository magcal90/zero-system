# Status Portal Contract

## Endpoint

- `GET /internal/status-portal`
- Served by `orchestrator-service` (`orchestrator-api` module).
- Read-only operational aggregation endpoint.

## Authentication

When `status.portal.auth.enabled=true`, HTTP Basic auth is required.

Required env vars in that mode:
- `STATUS_PORTAL_AUTH_USERNAME`
- `STATUS_PORTAL_AUTH_PASSWORD`

If auth is enabled and either value is blank, startup fails fast.

## Response Shape

```json
{
  "generatedAt": "2026-04-08T00:10:00Z",
  "overallStatus": "UP|DEGRADED|DOWN",
  "services": [
    {
      "service": "wallet",
      "url": "http://wallet-service:8080/actuator/health",
      "availability": "UP|DOWN",
      "httpStatus": 200,
      "healthStatus": "UP",
      "durationMs": 42,
      "error": null
    }
  ],
  "readinessGate": {
    "sourcePath": "/tmp/mvp2-readiness-summary.json",
    "available": true,
    "status": "PASS|FAIL|UNKNOWN",
    "mode": "strict|warn-only|null",
    "failedCount": 0,
    "failedPhase": null,
    "raw": {},
    "error": null
  },
  "alerts": {
    "enabled": false,
    "available": false,
    "firingCount": null,
    "totalCount": null,
    "error": null
  },
  "incidents": [
    {
      "file": "mvp2-readiness-summary-20260408.json",
      "generatedAt": "2026-04-08T00:00:00Z",
      "status": "PASS",
      "mode": "strict",
      "failedCount": 0,
      "failedPhase": null
    }
  ]
}
```

## Operational Sources

- Service health: configured `status.portal.targets.*` URLs.
- Gate status: JSON file at `status.portal.gate-summary-path`.
- Alerts (optional): Alertmanager API (`status.portal.alert-manager-api-url`) when enabled.
- Incidents: recent gate summary files from `status.portal.incident-history-dir` matching `status.portal.incident-history-glob`.

## Notes

- Endpoint is best-effort and resilient: source failures are surfaced in payload error fields.
- Intended for operational UI and automation, not business transaction APIs.
