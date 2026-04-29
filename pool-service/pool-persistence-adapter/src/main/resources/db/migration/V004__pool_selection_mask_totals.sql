ALTER TABLE pool_ledger
    ADD COLUMN IF NOT EXISTS selection_ref_totals TEXT;
