# 01 — Authentication, Admin and User Management

## Goal

Provide secure internal authentication and ADMIN-controlled account lifecycle before building clinic workflows.

## Scope

- Role enum: `ADMIN`, `DOCTOR`, `STAFF`.
- Initial ADMIN bootstrap from environment variables.
- Login with username or email and BCrypt password verification.
- Short-lived JWT access tokens.
- Opaque refresh tokens with SHA-256 hash storage, expiry, revocation and rotation.
- HttpOnly refresh cookie.
- Logout and refresh endpoints.
- Current-user endpoint (`/me`).
- ADMIN-only create/list/activate/deactivate DOCTOR and STAFF accounts.
- ADMIN-only paginated audit-log read API.
- Audit records for sensitive authentication and admin operations.
- No public registration.
- Additional ADMIN creation disabled in normal user creation workflow.

## Latest model decisions

`Role` is a Java enum stored in `users.role`; do not use a Role entity, RoleRepository, RoleSeeder, `roles` table or `user_roles` table in the latest design.

`User` uses UUID, username, email, passwordHash, enum role, boolean `active` mapped to `is_active`, createdAt and updatedAt. The latest model does not include `mustChangePassword`, `enabled`, `fullName` or a role collection.

`RefreshToken` keeps a protected JPA no-args constructor. Services in other packages must create tokens through a static factory, e.g. `RefreshToken.create(user, tokenHash, expiresAt)`, not `new RefreshToken()`.

`AuditLog` stores actor UUID/username snapshots and deliberately has no FK to `users`, so logs survive user deletion.

## Implementation order

1. Inspect current foundation, migration history and existing source.
2. Confirm enum role mapping and user repository uses UUID IDs and case-insensitive username/email queries.
3. Confirm bootstrap ADMIN behavior and secret configuration.
4. Implement `CustomUserDetails` and `ClinicUserDetailsService` against the enum role model.
5. Implement JWT utility and filter. Do not trust role claims from the JWT; load current active user and role from DB.
6. Implement refresh token generation, hash persistence, expiry and revocation.
7. Implement atomic refresh rotation using a database row lock (`PESSIMISTIC_WRITE` or equivalent).
8. Wire login, refresh, logout and `/me` controller endpoints.
9. Configure request authorization and method security. Use `hasRole("ADMIN")`.
10. Implement admin create/list/status operations. Prevent self-deactivation and deactivation of the last active ADMIN.
11. Generate temporary passwords with `SecureRandom`, hash before storage, return raw password once only.
12. Add audit writes for login success/failure, token lifecycle and admin user operations.
13. Add pagination and access control for audit-log reads.
14. Add tests and update progress docs.

## Audit actions

At minimum:
- `LOGIN_SUCCESS`
- `LOGIN_FAILED`
- `REFRESH_TOKEN_ISSUED`
- `REFRESH_TOKEN_ROTATED`
- `REFRESH_TOKEN_REVOKED`
- `USER_CREATED`
- `USER_ACTIVATED`
- `USER_DEACTIVATED`
- `USER_LIST_VIEWED`
- audit-log viewing event if the audit viewer is treated as sensitive.

Successful business audit rows should be written in the same transaction as the business mutation. Failed login attempts may use a separate transaction so the failure is retained.

Never log/audit raw passwords, password hashes, JWTs, refresh tokens, refresh token hashes, cookies, OTPs or patient clinical data.

## Security requirements / known gaps to close

- Cookie-based refresh/logout endpoints need CSRF protection or strict Origin/Referer validation with an explicit allow-list. SameSite alone is not enough.
- Explicit CORS allow-list; no wildcard origin with credentials.
- Refresh token rotation must be atomic and reject replay.
- Deactivating a user must revoke active refresh tokens in the same business operation.
- Decide access-token revocation behavior. Short TTL bounds exposure but is not instant revocation.
- Implement password change/reset and a first-login credential lifecycle. Do not assume `mustChangePassword` exists; latest User model removed it.
- Add login rate limiting/lockout.
- Ensure Swagger/OpenAPI and actuator are appropriately restricted in production.
- Avoid trusting forwarded IP headers unless behind a configured trusted proxy.

## Tests to write

- Username and email login.
- Invalid credentials produce generic response.
- Inactive account cannot authenticate.
- JWT expiry/issuer/type/signature validation.
- Current DB role is used, not a token role claim.
- Refresh token stored only as hash.
- Refresh rotation invalidates old token.
- Concurrent refresh/replay cannot issue multiple valid successors.
- Logout revokes refresh token and clears cookie.
- ADMIN can create/list/update users; DOCTOR/STAFF/anonymous cannot.
- Additional ADMIN creation rejected.
- Self-deactivation rejected.
- Last active ADMIN deactivation rejected.
- User create/status/list audit events recorded.
- Audit survives user deletion.
- Sensitive token/password values never appear in audit details.

## Acceptance criteria

- [ ] Authentication lifecycle endpoints wired and role-protected correctly.
- [ ] Refresh rotation and logout are implemented.
- [ ] User management endpoints work with current enum model.
- [ ] Audit coverage and transaction semantics are correct.
- [ ] Password lifecycle, rate limiting and CSRF/Origin defense are implemented or explicitly documented as a release blocker.
- [ ] Tests are written.
- [ ] API docs and progress ledger updated.

## Dependencies

Requires `00_plan.md` foundation. Phase 02 depends on stable authentication and role enforcement.
