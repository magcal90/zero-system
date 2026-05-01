ALTER TABLE online_sale_bet
    ADD COLUMN IF NOT EXISTS request_id VARCHAR(128);

UPDATE online_sale_bet
SET request_id = COALESCE(request_id, sale_id::text)
WHERE request_id IS NULL;

ALTER TABLE online_sale_bet
    ALTER COLUMN request_id SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS ux_online_sale_bet_request_id ON online_sale_bet(request_id);
