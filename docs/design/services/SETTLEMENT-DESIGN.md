# Settlement Service – Design (CQRS + Batch + Kafka)


## 1. Purpose & Scope
The Settlement Service computes final payouts for accepted bets once races are completed (“All Clear”), updates internal ledgers, and emits settlement events to credit wallets. It maintains a local **projection** of accepted bets (CQRS read model) built from **Bet Pool Service** events to enable fast, decoupled processing.


## 2. Roles & Responsibilities
- Consume `BetRegistered`, `BetCancelled` to maintain `bet_projection`.
- Consume `RaceResultPublished` to trigger `SettleRaceJob` (Spring Batch).
- Apply rules: dividends, dead-heats, voids/abandonments, rounding/truncation.
- Persist `settlement_ledger`, update projection status to `SETTLED`.
- Publish `BetSettled` for Wallet credits and statements.
- Archive settled data and support replay/audit.


## 3. Key Interactions (see diagrams)
- `settlement-sequence.puml` – inter-service flow and batch steps.
- `settlement-data-lifecycle.puml` – data states, retention, archival.
- `settlement-component.puml` – components, topics, databases, ownership.


## 4. Data Model (projection minimal schema)
```sql
CREATE TABLE bet_projection (
bet_id VARCHAR(64) PRIMARY KEY,
race_id VARCHAR(32) NOT NULL,
pool_id VARCHAR(32) NOT NULL,
bettor_id VARCHAR(64),
stake_cents BIGINT NOT NULL,
currency CHAR(3) NOT NULL,
selections_json JSONB NOT NULL,
num_combinations INT NOT NULL,
status VARCHAR(16) NOT NULL DEFAULT 'ACCEPTED',
payout_cents BIGINT DEFAULT 0,
last_event_ver BIGINT NOT NULL,
last_event_at TIMESTAMP NOT NULL,
created_at TIMESTAMP NOT NULL DEFAULT now(),
updated_at TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX idx_betproj_race_status ON bet_projection(race_id, status);