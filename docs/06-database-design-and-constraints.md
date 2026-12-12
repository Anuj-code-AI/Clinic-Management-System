# Database design and constraints

## Existing migrations
- V1: users, refresh_tokens, audit_logs.
- V2: patients, patient_consents.
- Next migration: V3, after final schema review. Do not edit V1/V2.

## Planned Phase 03 tables
- `appointments`
- `otp_challenges`
- `doctor_availabilities`
- `queue_entries`
- `daily_queue_counters` (required for safe shared allocation)

Reconcile exact SQL columns with the designed JPA entities before writing V3.

## Relationships
- Appointment -> Patient: mandatory.
- QueueEntry -> Patient: mandatory.
- QueueEntry -> Appointment: optional; present for online reservation, null for walk-in.
- DailyQueueCounter keyed by clinic date.
- OTP challenge stores normalized phone and HMAC hash, not plaintext OTP.

## Required constraints/indexes
- Unique `(queue_date, queue_number)` on queue entries.
- Unique `appointment_id` on queue entries; PostgreSQL permits multiple nulls for walk-ins.
- Partial unique index on `(appointment_date, start_time)` for active slot-holding statuses (expected `BOOKED`, `CONFIRMED`, `CHECKED_IN`). Confirm final lifecycle statuses before migration.
- Foreign keys to Patient and Appointment.
- Check constraints for valid enum values and nonnegative counter.
- Indexes for appointment date/status, queue date/status, patient lookup, OTP phone/status/expiry and availability weekday/active.

## Counter
Suggested columns: `queue_date DATE PRIMARY KEY`, `last_allocated_number INTEGER NOT NULL CHECK (last_allocated_number >= 0)`, `updated_at TIMESTAMPTZ NOT NULL`.
Use PostgreSQL atomic upsert with `ON CONFLICT ... DO UPDATE ... RETURNING`, or another proven database-level serialization method. Counter update and QueueEntry insert must share one transaction so rollback also rolls back the increment.
