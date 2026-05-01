DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'ck_settlement_bet_canonical_selection_identity'
    ) THEN
        ALTER TABLE settlement_bet
            ADD CONSTRAINT ck_settlement_bet_canonical_selection_identity
            CHECK (
                COALESCE(selection_key, '') <> ''
                OR selection_mask_1 <> 0
                OR selection_mask_2 <> 0
                OR selection_mask_3 <> 0
                OR selection_mask_4 <> 0
            );
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'ck_bet_settlement_canonical_selection_identity'
    ) THEN
        ALTER TABLE bet_settlement
            ADD CONSTRAINT ck_bet_settlement_canonical_selection_identity
            CHECK (
                COALESCE(selection_key, '') <> ''
                OR selection_mask_1 <> 0
                OR selection_mask_2 <> 0
                OR selection_mask_3 <> 0
                OR selection_mask_4 <> 0
            );
    END IF;
END $$;
