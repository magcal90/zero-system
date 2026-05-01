ALTER TABLE settlement_bet
    ADD COLUMN IF NOT EXISTS selection_mask_1 BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS selection_mask_2 BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS selection_mask_3 BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS selection_mask_4 BIGINT NOT NULL DEFAULT 0;

ALTER TABLE bet_settlement
    ADD COLUMN IF NOT EXISTS selection_mask_1 BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS selection_mask_2 BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS selection_mask_3 BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS selection_mask_4 BIGINT NOT NULL DEFAULT 0;

CREATE INDEX IF NOT EXISTS idx_settlement_bet_pool_selection_masks
    ON settlement_bet (pool_id, selection_mask_1, selection_mask_2, selection_mask_3, selection_mask_4);

CREATE INDEX IF NOT EXISTS idx_bet_settlement_pool_selection_masks
    ON bet_settlement (pool_id, selection_mask_1, selection_mask_2, selection_mask_3, selection_mask_4);
