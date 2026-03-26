# Task 084: Notification Webhook Simulator Pack

## Status
Completed.

## Goal
Provide a concrete webhook simulator sink and inspectable replay path for notification demos.

## Scope
1. Add local webhook simulator endpoint/container.
2. Capture delivered payloads for replay and verification.
3. Integrate simulator flow into runtime proof docs/scripts.

## Acceptance
1. Notification delivery can be demonstrated against a real simulator endpoint.
2. Delivered payloads are stored and inspectable.
3. Replay/testing flow is documented and reproducible.

## Regression Gate
- `./scripts/run_notification_runtime_proof.sh`
