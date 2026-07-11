CREATE TABLE IF NOT EXISTS settlement_resulting_pool_snapshot (
    pool_id VARCHAR(255) PRIMARY KEY,
    race_id VARCHAR(255) NOT NULL,
    pool_type VARCHAR(255) NOT NULL,
    gross_total NUMERIC(19, 2),
    net_total NUMERIC(19, 2),
    selection_totals VARCHAR(4000),
    state VARCHAR(255),
    snapshot_at TIMESTAMP WITH TIME ZONE,
    total_bets BIGINT,
    currency VARCHAR(3),
    commission_rate NUMERIC(19, 8)
);

CREATE INDEX IF NOT EXISTS idx_settlement_resulting_pool_snapshot_race
    ON settlement_resulting_pool_snapshot (race_id);

CREATE TABLE IF NOT EXISTS settlement_resulting_race_result (
    race_id VARCHAR(255) PRIMARY KEY,
    placings VARCHAR(4000),
    scratched_runners VARCHAR(1000),
    published_at TIMESTAMP WITH TIME ZONE,
    rule_version VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS settlement_resulting_dividend_declaration (
    declaration_key VARCHAR(511) PRIMARY KEY
);
