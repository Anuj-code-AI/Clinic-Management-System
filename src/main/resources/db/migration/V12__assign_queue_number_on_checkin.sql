-- Online reservations do not receive a queue token until an actual check-in.
-- Walk-ins continue receiving a token immediately at registration.
ALTER TABLE queue_entries
    ALTER COLUMN queue_number DROP NOT NULL;

ALTER TABLE queue_entries
    DROP CONSTRAINT IF EXISTS chk_queue_entries_queue_number;

ALTER TABLE queue_entries
    ADD CONSTRAINT chk_queue_entries_queue_number
    CHECK (queue_number IS NULL OR queue_number > 0);

-- Existing online reservations were previously assigned a number at booking.
-- Clear those numbers so they cannot appear to have joined the live queue.
UPDATE queue_entries
SET queue_number = NULL
WHERE source = 'ONLINE_APPOINTMENT'
  AND checked_in_at IS NULL;

-- Remove counter increments that came only from old, not-yet-arrived online reservations.
-- Preserve the highest token actually assigned to a walk-in/check-in for each date.
UPDATE daily_queue_counters c
SET last_allocated_number = COALESCE((
    SELECT MAX(q.queue_number)
    FROM queue_entries q
    WHERE q.queue_date = c.queue_date
      AND q.queue_number IS NOT NULL
), 0),
updated_at = CURRENT_TIMESTAMP;
