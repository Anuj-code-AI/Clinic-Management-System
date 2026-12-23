expiry_date DATE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_stock_items_qty CHECK (quantity_on_hand >= 0),
    CONSTRAINT chk_stock_items_reorder CHECK (reorder_level >= 0)
);

CREATE UNIQUE INDEX uk_stock_items_name_lower
    ON stock_items (LOWER(name));

CREATE TABLE stock_movements (
                                 id UUID PRIMARY KEY,
                                 item_id UUID NOT NULL REFERENCES stock_items(id),
                                 type VARCHAR(20) NOT NULL,
                                 delta INTEGER NOT NULL,
                                 quantity_after INTEGER NOT NULL,
                                 reason VARCHAR(255),
                                 performed_by_user_id UUID NOT NULL REFERENCES users(id),
                                 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                 CONSTRAINT chk_stock_movements_type
                                     CHECK (type IN ('RECEIVE','DISPENSE','ADJUST','WRITE_OFF')),
                                 CONSTRAINT chk_stock_movements_delta CHECK (delta <> 0)
);

CREATE INDEX idx_stock_movements_item_created
    ON stock_movements(item_id, created_at DESC);
