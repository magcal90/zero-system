# Workflow Orchestrator – Event Flow


## 1. Overview
Coordinates multi-leg or roll bets and system workflows (e.g., FTP transfers, API chains).


## 2. High-Level Event Chain
| Stage | Event | Source | Consumer | Purpose |
|--------|--------|----------|-----------|----------|
| 1 | `LegSettled` | Settlement | Orchestrator | Trigger next leg |
| 2 | `RollBetContinued` | Orchestrator | Wagering | Place next leg |
| 3 | `MultiLegBetCompleted` | Orchestrator | Wallet | Final payout trigger |
| 4 | `WorkflowCompleted` | Orchestrator | Notification / BI | Signal completion |


## 3. Kafka Topics
- `leg.settled.v1`
- `rollbet.continued`
- `multiLeg.completed`
- `workflow.completed`


## 4. Retry / Compensate
- Detect failed leg continuation and retry within workflow window.
