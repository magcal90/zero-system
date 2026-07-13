ALTER TABLE settlement_declared_dividend
    ADD COLUMN IF NOT EXISTS pool_type VARCHAR(64);
