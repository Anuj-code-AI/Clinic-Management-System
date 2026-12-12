
-- =========================================
-- USERS
-- =========================================

CREATE TABLE users (
                       id UUID PRIMARY KEY,
                       user_name VARCHAR(120) NOT NULL,
                       email VARCHAR(160) NOT NULL UNIQUE,
                       password_hash VARCHAR(100) NOT NULL,
                       role VARCHAR(20) NOT NULL,
                       is_active BOOLEAN NOT NULL DEFAULT TRUE,

                       created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                       updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                       CONSTRAINT chk_users_role
                           CHECK (role IN ('ADMIN', 'DOCTOR', 'STAFF'))
);


-- =========================================
-- REFRESH TOKENS
-- =========================================

CREATE TABLE refresh_tokens (
                                id UUID PRIMARY KEY,

                                user_id UUID NOT NULL,
                                token_hash VARCHAR(64) NOT NULL UNIQUE,

                                expires_at TIMESTAMPTZ NOT NULL,
                                revoked_at TIMESTAMPTZ,

                                created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                CONSTRAINT fk_refresh_tokens_user
                                    FOREIGN KEY (user_id)
                                        REFERENCES users(id)
                                        ON DELETE CASCADE
);

CREATE INDEX idx_refresh_tokens_user_id
    ON refresh_tokens(user_id);

CREATE INDEX idx_refresh_tokens_expires_at
    ON refresh_tokens(expires_at);


-- =========================================
-- AUDIT LOGS
-- =========================================

CREATE TABLE audit_logs (
                            id UUID PRIMARY KEY,

                            actor_user_id UUID,
                            actor_username VARCHAR(60),

                            action VARCHAR(80) NOT NULL,
                            entity_type VARCHAR(80),
                            entity_id VARCHAR(80),

                            ip_address VARCHAR(64),
                            details TEXT,

                            created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_logs_actor_user_id
    ON audit_logs(actor_user_id);

CREATE INDEX idx_audit_logs_created_at
    ON audit_logs(created_at);

CREATE INDEX idx_audit_logs_action
    ON audit_logs(action);
