ALTER TABLE online_sale_bet
    ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(128);

UPDATE online_sale_bet
SET correlation_id = COALESCE(correlation_id, request_id)
WHERE correlation_id IS NULL;

ALTER TABLE online_sale_bet
    ALTER COLUMN correlation_id SET NOT NULL;

CREATE INDEX IF NOT EXISTS idx_online_sale_bet_correlation_id ON online_sale_bet(correlation_id);
