-- =========================================
-- PHASE 03: APPOINTMENTS
-- =========================================

CREATE TABLE appointments (
    id UUID PRIMARY KEY,
    patient_id UUID NOT NULL,
    appointment_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    status VARCHAR(30) NOT NULL,
    source VARCHAR(20) NOT NULL,
    booking_reference VARCHAR(40) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_appointments_patient
        FOREIGN KEY (patient_id)
        REFERENCES patients(id),

    CONSTRAINT chk_appointments_status
        CHECK (status IN (
            'BOOKED',
            'CONFIRMED',
            'CHECKED_IN',
            'COMPLETED',
            'CANCELLED',
            'NO_SHOW'
        )),

    CONSTRAINT chk_appointments_source
        CHECK (source IN ('ONLINE', 'STAFF')),

    CONSTRAINT chk_appointments_time_range
        CHECK (start_time < end_time)
);

CREATE INDEX idx_appointments_patient_id
    ON appointments(patient_id);

CREATE INDEX idx_appointments_date_status
    ON appointments(appointment_date, status);

-- A slot is occupied while an appointment is booked, confirmed, or checked in.
-- Cancelled, completed, and no-show appointments do not block the slot.
-- This assumes one doctor and fixed, aligned 20-minute slots.
CREATE UNIQUE INDEX uk_appointments_active_slot
    ON appointments(appointment_date, start_time)
    WHERE status IN ('BOOKED', 'CONFIRMED', 'CHECKED_IN');


-- =========================================
-- DOCTOR AVAILABILITY
-- =========================================

CREATE TABLE doctor_availability (
    id UUID PRIMARY KEY,
    day_of_week VARCHAR(15) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_doctor_availability_day
        CHECK (day_of_week IN (
            'MONDAY',
            'TUESDAY',
            'WEDNESDAY',
            'THURSDAY',
            'FRIDAY',
            'SATURDAY',
            'SUNDAY'
        )),

    CONSTRAINT chk_doctor_availability_time_range
        CHECK (start_time < end_time)
);

CREATE INDEX idx_doctor_availability_day_active
    ON doctor_availability(day_of_week, active);


-- =========================================
-- OTP CHALLENGES
-- =========================================

CREATE TABLE otp_challenges (
    id UUID PRIMARY KEY,
    phone VARCHAR(20) NOT NULL,
    otp_hash VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    verified_at TIMESTAMPTZ,
    consumed_at TIMESTAMPTZ,
    attempt_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_otp_challenges_status
        CHECK (status IN (
            'PENDING',
            'VERIFIED',
            'CONSUMED',
            'EXPIRED',
            'LOCKED',
            'SUPERSEDED'
        )),

    CONSTRAINT chk_otp_challenges_attempt_count
        CHECK (attempt_count >= 0)
);

CREATE INDEX idx_otp_challenges_phone_created
    ON otp_challenges(phone, created_at);

CREATE INDEX idx_otp_challenges_status_expires
    ON otp_challenges(status, expires_at);


-- =========================================
-- DAILY QUEUE COUNTERS
-- =========================================

CREATE TABLE daily_queue_counters (
    queue_date DATE PRIMARY KEY,
    last_allocated_number INTEGER NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_daily_queue_counters_last_number
        CHECK (last_allocated_number >= 0)
);


-- =========================================
-- QUEUE ENTRIES
-- =========================================

CREATE TABLE queue_entries (
    id UUID PRIMARY KEY,
    patient_id UUID NOT NULL,
    appointment_id UUID UNIQUE,
    queue_date DATE NOT NULL,
    queue_number INTEGER NOT NULL,
    source VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    checked_in_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_queue_entries_patient
        FOREIGN KEY (patient_id)
        REFERENCES patients(id),

    CONSTRAINT fk_queue_entries_appointment
        FOREIGN KEY (appointment_id)
        REFERENCES appointments(id),

    CONSTRAINT uk_queue_date_number
        UNIQUE (queue_date, queue_number),

    CONSTRAINT chk_queue_entries_queue_number
        CHECK (queue_number > 0),

    CONSTRAINT chk_queue_entries_source
        CHECK (source IN ('ONLINE_APPOINTMENT', 'WALK_IN')),

    CONSTRAINT chk_queue_entries_status
        CHECK (status IN (
            'RESERVED',
            'WAITING',
            'IN_CONSULTATION',
            'COMPLETED',
            'SKIPPED',
            'CANCELLED',
            'EXPIRED'
        )),

    CONSTRAINT chk_queue_entries_source_appointment
        CHECK (
            (source = 'ONLINE_APPOINTMENT' AND appointment_id IS NOT NULL)
            OR
            (source = 'WALK_IN' AND appointment_id IS NULL)
        )
);

CREATE INDEX idx_queue_date_status
    ON queue_entries(queue_date, status);

CREATE INDEX idx_queue_patient_id
    ON queue_entries(patient_id);
