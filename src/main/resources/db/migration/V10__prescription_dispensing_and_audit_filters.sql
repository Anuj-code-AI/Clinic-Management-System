-- Draft metadata is already stored in V7; no schema change is needed for PATCH.

ALTER TABLE prescription_items
    ADD COLUMN stock_item_id UUID NULL REFERENCES stock_items(id),
    ADD COLUMN dispensed_quantity INTEGER NOT NULL DEFAULT 0,
    ADD CONSTRAINT chk_prescription_items_dispensed_quantity
        CHECK (dispensed_quantity >= 0 AND dispensed_quantity <= quantity);

CREATE INDEX idx_prescription_items_stock_item_id ON prescription_items(stock_item_id);

CREATE TABLE prescription_dispensing (
    id UUID PRIMARY KEY,
    prescription_item_id UUID NOT NULL REFERENCES prescription_items(id),
    stock_item_id UUID NOT NULL REFERENCES stock_items(id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    action VARCHAR(20) NOT NULL CHECK (action IN ('DISPENSE','REVERSAL')),
    original_dispensing_id UUID NULL UNIQUE REFERENCES prescription_dispensing(id),
    performed_by_user_id UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_dispensing_original_action CHECK (
        (action = 'DISPENSE' AND original_dispensing_id IS NULL) OR
        (action = 'REVERSAL' AND original_dispensing_id IS NOT NULL)
    )
);
CREATE INDEX idx_prescription_dispensing_item_created
    ON prescription_dispensing(prescription_item_id, created_at DESC);
CREATE INDEX idx_audit_logs_entity_id ON audit_logs(entity_id);
CREATE INDEX idx_audit_logs_entity_type ON audit_logs(entity_type);
