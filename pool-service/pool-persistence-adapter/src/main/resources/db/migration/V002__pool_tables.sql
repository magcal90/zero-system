CREATE TABLE IF NOT EXISTS pool_definition (
    pool_id VARCHAR(64) PRIMARY KEY,
    race_id VARCHAR(64) NOT NULL,
    pool_type VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    commission_rate NUMERIC(5,4),
    minimum_stake NUMERIC(19,2),
    currency CHAR(3) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_pool_definition_race
    ON pool_definition (race_id);

CREATE TABLE IF NOT EXISTS pool_ledger (
    pool_id VARCHAR(64) PRIMARY KEY,
    pool_type VARCHAR(32) NOT NULL,
    total_stake NUMERIC(19,2) NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL,
    selection_totals TEXT,
    total_bets BIGINT,
    race_id VARCHAR(64),
    currency CHAR(3),
    commission_rate NUMERIC(5,4),
    updated_at TIMESTAMPTZ NOT NULL,
    locked_at TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS pool_pending_bet (
    bet_id VARCHAR(64) PRIMARY KEY,
    payload TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_pool_pending_bet_created_at
    ON pool_pending_bet (created_at);

CREATE TABLE IF NOT EXISTS pool_odds_projection (
    pool_id VARCHAR(64) PRIMARY KEY,
    race_id VARCHAR(64) NOT NULL,
    pool_type VARCHAR(32) NOT NULL,
    gross_amount NUMERIC(19,2) NOT NULL,
    net_amount NUMERIC(19,2) NOT NULL,
    currency CHAR(3) NOT NULL,
    estimated_dividends TEXT,
    updated_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_pool_odds_race
    ON pool_odds_projection (race_id);

CREATE INDEX IF NOT EXISTS idx_pool_odds_expires
    ON pool_odds_projection (expires_at);
