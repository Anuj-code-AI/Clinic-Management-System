-- =========================================
-- PATIENTS
-- =========================================

CREATE TABLE patients (
                          id UUID PRIMARY KEY,

                          full_name VARCHAR(150) NOT NULL,
                          phone VARCHAR(20) NOT NULL,
                          email VARCHAR(150),

                          date_of_birth DATE,
                          gender VARCHAR(30),
                          address VARCHAR(500),

                          active BOOLEAN NOT NULL DEFAULT TRUE,

                          created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                          CONSTRAINT chk_patients_gender
                              CHECK (
                                  gender IS NULL OR
                                  gender IN (
                                             'MALE',
                                             'FEMALE',
                                             'OTHER',
                                             'PREFER_NOT_TO_SAY'
                                      )
                                  )
);

CREATE INDEX idx_patients_full_name
    ON patients(LOWER(full_name));

CREATE INDEX idx_patients_phone
    ON patients(phone);

CREATE INDEX idx_patients_active
    ON patients(active);

CREATE INDEX idx_patients_created_at
    ON patients(created_at);


-- =========================================
-- PATIENT CONSENTS
-- =========================================

CREATE TABLE patient_consents (
                                  id UUID PRIMARY KEY,

                                  patient_id UUID NOT NULL,

                                  consent_type VARCHAR(60) NOT NULL,
                                  granted BOOLEAN NOT NULL,

                                  recorded_by_user_id UUID,
                                  recorded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                  CONSTRAINT fk_patient_consents_patient
                                      FOREIGN KEY (patient_id)
                                          REFERENCES patients(id),

                                  CONSTRAINT chk_patient_consents_type
                                      CHECK (
                                          consent_type IN (
                                                           'DATA_PROCESSING',
                                                           'WHATSAPP_PRESCRIPTION_DELIVERY',
                                                           'TESTIMONIAL_PUBLICATION'
                                              )
                                          )
);

CREATE INDEX idx_patient_consents_patient_id
    ON patient_consents(patient_id);

CREATE INDEX idx_patient_consents_patient_type_recorded
    ON patient_consents(patient_id, consent_type, recorded_at DESC);

CREATE INDEX idx_patient_consents_recorded_by
    ON patient_consents(recorded_by_user_id);