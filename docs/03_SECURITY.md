# 03 — Security Requirements and Current Design

## Authentication

- BCrypt for password hashes.
- Short-lived JWT access token (current discussed configuration: 10 minutes; verify actual configuration).
- Opaque refresh token generated from cryptographically secure random bytes.
- Persist only SHA-256 hash of refresh token.
- Refresh tokens have expiry and revocation timestamps.
- Refresh rotation must invalidate the old token and issue a replacement atomically.
- User active state and role are loaded from the database for protected requests; do not trust role claims in JWT.
- Deactivated users must be rejected on subsequent authenticated requests.

## Authorization

- Roles: `ADMIN`, `DOCTOR`, `STAFF`.
- Authorities use `ROLE_ADMIN`, `ROLE_DOCTOR`, `ROLE_STAFF`.
- Use `hasRole("ADMIN")` for ADMIN-only methods/endpoints.
- `@EnableMethodSecurity` is required for `@PreAuthorize`.
- Protect APIs server-side. Frontend route separation and subdomains do not provide authorization.
- No public registration.
- Only the intended public endpoints should be explicitly permitted. Do not accidentally permit all `/api/**`.
- Public booking/OTP endpoints will need narrowly scoped matchers when those modules are introduced.

## Refresh cookie and browser security

The discussed refresh cookie is HttpOnly, scoped to the auth path, and configured with Secure and SameSite attributes. Verify the actual `RefreshCookieFactory` package and property names before wiring it into controllers.

Critical: if refresh/logout endpoints authenticate using an automatically sent cookie, disabling CSRF without another defense is unsafe. SameSite alone is not a complete CSRF defense.

Before production, implement and test one of:
- CSRF protection suitable for the cookie-based refresh/logout flow; or
- strict Origin/Referer validation with an explicit allow-list and correct proxy handling, plus appropriate cookie settings.

Use HTTPS in production. Configure CORS with an explicit frontend origin allow-list; do not use wildcard origins with credentials.

## JWT and logout limitations

A stateless access token remains usable until expiry unless the server checks revocation/user state or uses another revocation mechanism. The short access-token lifetime bounds but does not eliminate this window.

Choose and document the access-token revocation strategy. The current discussed filter checks active user state and current role from the database on each request; verify that this is what the repository implements.

## Account lifecycle

- Admin creates DOCTOR/STAFF accounts.
- Bootstrap ADMIN is configured through environment variables and must not be committed to source control.
- Temporary password is returned once and never logged or audited.
- Password change/reset and first-login credential lifecycle are not yet established by the latest entity model. Implement before production.
- Deactivating a user should revoke their active refresh tokens in the same business operation.
- Prevent self-deactivation and deactivation of the last active ADMIN.
- Consider login throttling/rate limiting and monitoring for repeated failures.

## Secrets and operational security

- `APP_JWT_SECRET` must be high entropy and supplied securely per environment.
- Never commit real credentials, JWT secrets, Twilio credentials or bootstrap passwords.
- Do not expose stack traces, SQL errors, secrets, OTPs or tokens in API responses.
- Do not log Authorization headers, cookies or raw tokens.
- Swagger/OpenAPI should be disabled or access-controlled in production.
- Actuator should expose only necessary health/readiness information; do not expose environment/configuration details.
