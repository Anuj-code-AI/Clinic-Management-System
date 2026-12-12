# Security Requirements

- BCrypt password hashes.
- Short-lived JWT access tokens; opaque random refresh tokens stored only as SHA-256 hashes.
- Refresh rotation must be atomic and reject reuse/replay.
- Load active user and current role from DB; do not trust role claims in JWT.
- Authorities use `ROLE_ADMIN`, `ROLE_DOCTOR`, `ROLE_STAFF`; use `hasRole("ADMIN")`.
- No public registration; ADMIN creates DOCTOR/STAFF.
- Deactivation must revoke refresh tokens. Decide/implement access-token revocation strategy.
- Cookie-based refresh/logout requires CSRF protection or strict Origin/Referer validation. SameSite alone is insufficient.
- Explicit CORS allow-list; no wildcard origin with credentials.
- Rate-limit login and OTP endpoints.
- Use HTTPS in production. Secrets must be environment/secret-manager supplied.
- Do not log passwords, hashes, JWTs, refresh tokens, cookies, OTPs or clinical data.
- Restrict Swagger and actuator in production.
- Validate Twilio webhook signatures.
- Protect patient records and prescription PDFs with authorization and controlled access.
