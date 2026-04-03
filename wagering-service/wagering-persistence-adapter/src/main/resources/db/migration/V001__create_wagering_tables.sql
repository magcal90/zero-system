CREATE TABLE IF NOT EXISTS wagering_ticket (
    ticket_id VARCHAR(64) PRIMARY KEY,
    request_id VARCHAR(64) UNIQUE,
    correlation_id VARCHAR(64),
    account_id VARCHAR(64),
    channel VARCHAR(32),
    currency VARCHAR(8),
    created_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(32) NOT NULL,
    accepted_count INTEGER NOT NULL,
    rejected_count INTEGER NOT NULL,
    accepted_bets TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_wagering_ticket_account ON wagering_ticket(account_id);

CREATE TABLE IF NOT EXISTS wagering_bet_saga (
    request_id VARCHAR(64) PRIMARY KEY,
    ticket_id VARCHAR(64) UNIQUE NOT NULL,
    correlation_id VARCHAR(64),
    account_id VARCHAR(64),
    wallet_id VARCHAR(64),
    channel VARCHAR(32),
    currency VARCHAR(8),
    status VARCHAR(48) NOT NULL,
    total_stake NUMERIC(19,4) NOT NULL,
    bet_descriptors TEXT NOT NULL,
    created_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ,
    wallet_debited_at TIMESTAMPTZ,
    failure_reason VARCHAR(128)
);

CREATE TABLE IF NOT EXISTS wagering_idempotency (
    request_id VARCHAR(64) NOT NULL,
    account_id VARCHAR(64) NOT NULL,
    ticket_id VARCHAR(64),
    status VARCHAR(32),
    expires_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (request_id, account_id)
);

CREATE TABLE IF NOT EXISTS outbox_message (
    id UUID PRIMARY KEY,
    aggregate_type VARCHAR(255) NOT NULL,
    aggregate_id VARCHAR(255) NOT NULL,
    event_type VARCHAR(255) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_outbox_status_created_at
    ON outbox_message (status, created_at);
