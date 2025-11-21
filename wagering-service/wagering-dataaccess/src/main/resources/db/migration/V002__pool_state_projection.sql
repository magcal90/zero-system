CREATE TABLE IF NOT EXISTS wagering_pool_state (
    pool_id VARCHAR(64) PRIMARY KEY,
    race_id VARCHAR(64),
    accepting BOOLEAN NOT NULL,
    close_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_wagering_pool_state_race
    ON wagering_pool_state (race_id);
