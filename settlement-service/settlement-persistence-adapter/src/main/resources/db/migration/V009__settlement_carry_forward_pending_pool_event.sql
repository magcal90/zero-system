CREATE TABLE IF NOT EXISTS settlement_carry_forward_pending_pool_event (
    race_id VARCHAR(255) NOT NULL,
    pool_type VARCHAR(64) NOT NULL,
    pool_availability VARCHAR(64) NOT NULL,
    source_occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (race_id, pool_type)
);

CREATE INDEX IF NOT EXISTS idx_settlement_pending_pool_event_race
    ON settlement_carry_forward_pending_pool_event (race_id);
