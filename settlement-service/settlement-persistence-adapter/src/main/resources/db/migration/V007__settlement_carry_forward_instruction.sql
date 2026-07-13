CREATE TABLE IF NOT EXISTS settlement_carry_forward_instruction (
    instruction_id VARCHAR(255) PRIMARY KEY,
    business_key VARCHAR(512) NOT NULL,
    source_dividend_declaration_id VARCHAR(255) NOT NULL,
    source_race_id VARCHAR(255) NOT NULL,
    source_meeting_id VARCHAR(255) NOT NULL,
    source_meeting_code VARCHAR(255) NOT NULL,
    source_zone VARCHAR(128),
    source_scheduled_start_time TIMESTAMP WITH TIME ZONE NOT NULL,
    source_race_number INTEGER NOT NULL,
    pool_type VARCHAR(64) NOT NULL,
    carry_forward_amount NUMERIC(19, 2) NOT NULL,
    target_race_id VARCHAR(255),
    target_meeting_id VARCHAR(255),
    target_zone VARCHAR(128),
    target_pool_type VARCHAR(64) NOT NULL,
    resolution_status VARCHAR(64) NOT NULL,
    resolution_reason VARCHAR(1000),
    retryable BOOLEAN NOT NULL,
    resolved_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT,
    CONSTRAINT uk_settlement_carry_forward_instruction_business
        UNIQUE (source_dividend_declaration_id, pool_type)
);

CREATE INDEX IF NOT EXISTS idx_settlement_carry_forward_instruction_retryable
    ON settlement_carry_forward_instruction (retryable, resolution_status);

CREATE INDEX IF NOT EXISTS idx_settlement_carry_forward_instruction_source_dividend
    ON settlement_carry_forward_instruction (source_dividend_declaration_id);
