CREATE TABLE IF NOT EXISTS settlement_declared_dividend (
    dividend_id VARCHAR(255) PRIMARY KEY,
    pool_id VARCHAR(255) NOT NULL,
    race_id VARCHAR(255) NOT NULL,
    declared_at TIMESTAMP WITH TIME ZONE NOT NULL,
    dividends VARCHAR(4000),
    rule_version VARCHAR(255),
    rounding_mode VARCHAR(255),
    currency VARCHAR(3),
    carry_forward_amount NUMERIC(19, 2),
    carry_forward BOOLEAN NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_settlement_declared_dividend_race
    ON settlement_declared_dividend (race_id, declared_at);
