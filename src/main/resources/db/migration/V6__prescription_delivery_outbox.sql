CREATE TABLE prescription_delivery_outbox (
                                              id UUID PRIMARY KEY,

                                              prescription_id UUID NOT NULL,
                                              patient_id UUID NOT NULL,

                                              recipient_phone VARCHAR(20) NOT NULL,

                                              status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

                                              attempt_count INTEGER NOT NULL DEFAULT 0,
                                              max_attempts INTEGER NOT NULL DEFAULT 5,

                                              next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                              twilio_message_sid VARCHAR(64),

                                              last_error TEXT,

                                              created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                              updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                              CONSTRAINT chk_prescription_delivery_status
                                                  CHECK (status IN (
                                                                    'PENDING',
                                                                    'PROCESSING',
                                                                    'SUBMITTED',
                                                                    'FAILED'
                                                      )),

                                              CONSTRAINT chk_prescription_delivery_attempts
                                                  CHECK (
                                                      attempt_count >= 0
                                                          AND max_attempts > 0
                                                          AND attempt_count <= max_attempts
                                                      )
);

CREATE INDEX idx_prescription_delivery_pending
    ON prescription_delivery_outbox (next_attempt_at, created_at)
    WHERE status = 'PENDING';