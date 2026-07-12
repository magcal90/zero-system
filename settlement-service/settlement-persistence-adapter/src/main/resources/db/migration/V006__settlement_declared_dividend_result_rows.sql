ALTER TABLE settlement_declared_dividend
    ADD COLUMN IF NOT EXISTS pool_outcome VARCHAR(64);

ALTER TABLE settlement_declared_dividend
    ADD COLUMN IF NOT EXISTS result_rows VARCHAR(8000);
