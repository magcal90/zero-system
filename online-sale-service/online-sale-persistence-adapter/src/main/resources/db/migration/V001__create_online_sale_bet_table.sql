CREATE TABLE IF NOT EXISTS online_sale_bet (
    sale_id UUID PRIMARY KEY,
    customer_id VARCHAR(128) NOT NULL,
    meeting_id VARCHAR(128) NOT NULL,
    race_no INTEGER NOT NULL,
    bet_type VARCHAR(64) NOT NULL,
    amount NUMERIC(19, 4) NOT NULL,
    currency VARCHAR(16) NOT NULL,
    selections TEXT NOT NULL,
    accepted_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_online_sale_bet_customer_id ON online_sale_bet(customer_id);
CREATE INDEX IF NOT EXISTS idx_online_sale_bet_meeting_race ON online_sale_bet(meeting_id, race_no);
