-- A prescription line can be dispensed once only. Any remainder is permanently closed.
ALTER TABLE prescription_items
    ADD COLUMN dispensing_closed BOOLEAN NOT NULL DEFAULT FALSE;

-- Existing lines with dispensing activity are treated as closed to prevent historical
-- partial quantities from being dispensed again after this rule is deployed.
UPDATE prescription_items
SET dispensing_closed = TRUE
WHERE dispensed_quantity > 0;
