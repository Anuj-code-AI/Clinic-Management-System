CREATE INDEX idx_queue_entries_reserved_expiry
    ON queue_entries (queue_date, appointment_id)
    WHERE status = 'RESERVED'
  AND appointment_id IS NOT NULL;