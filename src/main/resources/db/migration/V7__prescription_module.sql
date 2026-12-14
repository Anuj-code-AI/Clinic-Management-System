-- =========================================
-- PRESCRIPTIONS
-- =========================================

CREATE TABLE prescriptions (
                               id UUID PRIMARY KEY,

                               queue_entry_id UUID NOT NULL,
                               patient_id UUID NOT NULL,
                               doctor_user_id UUID NOT NULL,

                               patient_name_snapshot VARCHAR(150) NOT NULL,
                               patient_phone_snapshot VARCHAR(20) NOT NULL,
                               doctor_name_snapshot VARCHAR(120) NOT NULL,

                               diagnosis TEXT,
                               notes TEXT,
                               follow_up_date DATE,

                               status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',

                               prescribed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               finalized_at TIMESTAMPTZ,

                               created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                               CONSTRAINT fk_prescriptions_queue_entry
                                   FOREIGN KEY (queue_entry_id)
                                       REFERENCES queue_entries(id),

                               CONSTRAINT fk_prescriptions_patient
                                   FOREIGN KEY (patient_id)
                                       REFERENCES patients(id),

                               CONSTRAINT fk_prescriptions_doctor
                                   FOREIGN KEY (doctor_user_id)
                                       REFERENCES users(id),

                               CONSTRAINT uk_prescriptions_queue_entry
                                   UNIQUE (queue_entry_id),

                               CONSTRAINT chk_prescriptions_status
                                   CHECK (status IN ('DRAFT', 'FINALIZED', 'VOID')),

                               CONSTRAINT chk_prescriptions_finalized_at
                                   CHECK (
                                       (status = 'DRAFT' AND finalized_at IS NULL)
                                           OR
                                       (status IN ('FINALIZED', 'VOID') AND finalized_at IS NOT NULL)
                                       )
);

CREATE INDEX idx_prescriptions_patient_id
    ON prescriptions(patient_id);

CREATE INDEX idx_prescriptions_doctor_id
    ON prescriptions(doctor_user_id);

CREATE INDEX idx_prescriptions_created_at
    ON prescriptions(created_at DESC);


-- =========================================
-- PRESCRIPTION ITEMS
-- =========================================

CREATE TABLE prescription_items (
                                    id UUID PRIMARY KEY,

                                    prescription_id UUID NOT NULL,

                                    medicine_name VARCHAR(150) NOT NULL,
                                    dosage VARCHAR(100) NOT NULL,
                                    frequency VARCHAR(100) NOT NULL,

                                    duration_days INTEGER,
                                    quantity INTEGER NOT NULL,

                                    instructions TEXT,

                                    sort_order INTEGER NOT NULL DEFAULT 0,

                                    CONSTRAINT fk_prescription_items_prescription
                                        FOREIGN KEY (prescription_id)
                                            REFERENCES prescriptions(id)
                                            ON DELETE CASCADE,

                                    CONSTRAINT chk_prescription_items_duration
                                        CHECK (duration_days IS NULL OR duration_days > 0),

                                    CONSTRAINT chk_prescription_items_quantity
                                        CHECK (quantity > 0),

                                    CONSTRAINT chk_prescription_items_sort_order
                                        CHECK (sort_order >= 0)
);

CREATE INDEX idx_prescription_items_prescription_id
    ON prescription_items(prescription_id);


-- =========================================
-- CONNECT EXISTING PRESCRIPTION DELIVERY OUTBOX
-- =========================================

ALTER TABLE prescription_delivery_outbox
    ADD CONSTRAINT fk_prescription_delivery_prescription
        FOREIGN KEY (prescription_id)
            REFERENCES prescriptions(id);

ALTER TABLE prescription_delivery_outbox
    ADD CONSTRAINT fk_prescription_delivery_patient
        FOREIGN KEY (patient_id)
            REFERENCES patients(id);