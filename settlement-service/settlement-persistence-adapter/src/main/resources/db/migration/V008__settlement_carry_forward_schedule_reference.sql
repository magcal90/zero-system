CREATE TABLE IF NOT EXISTS settlement_carry_forward_race_schedule (
    race_id VARCHAR(255) PRIMARY KEY,
    meeting_id VARCHAR(255) NOT NULL,
    meeting_code VARCHAR(255) NOT NULL,
    zone_code VARCHAR(128) NOT NULL,
    race_number INTEGER NOT NULL,
    scheduled_start_time TIMESTAMP WITH TIME ZONE NOT NULL,
    race_status VARCHAR(64) NOT NULL,
    offered_pool_codes VARCHAR(1000),
    unavailable_pool_codes VARCHAR(1000),
    race_facts_updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    pool_facts_updated_at TIMESTAMP WITH TIME ZONE,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_settlement_carry_forward_schedule_meeting
    ON settlement_carry_forward_race_schedule (meeting_id, scheduled_start_time, race_number, race_id);

CREATE INDEX IF NOT EXISTS idx_settlement_carry_forward_schedule_zone
    ON settlement_carry_forward_race_schedule (zone_code, scheduled_start_time, race_number, race_id);

CREATE TABLE IF NOT EXISTS settlement_meeting_zone_mapping (
    mapping_id VARCHAR(255) PRIMARY KEY,
    meeting_code VARCHAR(255) NOT NULL,
    zone_code VARCHAR(128) NOT NULL,
    effective_from TIMESTAMP WITH TIME ZONE NOT NULL,
    effective_to TIMESTAMP WITH TIME ZONE,
    active BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT,
    CONSTRAINT uk_settlement_meeting_zone_mapping_exact_range
        UNIQUE (meeting_code, zone_code, effective_from, effective_to)
);

CREATE INDEX IF NOT EXISTS idx_settlement_meeting_zone_mapping_lookup
    ON settlement_meeting_zone_mapping (meeting_code, active, effective_from, effective_to);
