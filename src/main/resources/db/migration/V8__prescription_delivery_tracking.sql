ALTER TABLE prescription_delivery_outbox
DROP CONSTRAINT chk_prescription_delivery_status;

ALTER TABLE prescription_delivery_outbox
    ADD CONSTRAINT chk_prescription_delivery_status
        CHECK (status IN (
                          'PENDING',
                          'PROCESSING',
                          'SUBMITTED',
                          'DELIVERED',
                          'UNDELIVERED',
                          'FAILED'
            ));

CREATE INDEX idx_prescription_delivery_processing_recovery
    ON prescription_delivery_outbox (updated_at)
    WHERE status = 'PROCESSING';