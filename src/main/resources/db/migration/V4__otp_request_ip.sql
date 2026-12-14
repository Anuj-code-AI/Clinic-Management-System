ALTER TABLE otp_challenges
    ADD COLUMN request_ip VARCHAR(64);

CREATE INDEX idx_otp_challenges_request_ip_created
    ON otp_challenges(request_ip, created_at);