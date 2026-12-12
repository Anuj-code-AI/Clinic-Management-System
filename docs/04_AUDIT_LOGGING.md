# 04 — Audit Logging Contract

Audit logging is a core requirement for a clinic system. It must be deliberate, consistent and safe. An audit row should answer: who performed an action, what action occurred, which entity was affected, when it happened, and from which client address it originated where available.

## Entity design

`AuditLog` stores an actor snapshot:

- `actorUserId` (nullable UUID)
- `actorUsername` (nullable snapshot)
- `action`
- `entityType`
- `entityId`
- `ipAddress`
- safe `details`
- `createdAt`

Do not create a foreign key from `audit_logs.actor_user_id` to `users.id`. Audit history must survive account deletion.

## Admin user-management events

The current AdminService implementation contract must audit:

| Operation | Action |
|---|---|
| Create a DOCTOR/STAFF user | `USER_CREATED` |
| Activate an inactive user | `USER_ACTIVATED` |
| Deactivate an active user | `USER_DEACTIVATED` |
| View the user list | `USER_LIST_VIEWED` |

Do not create a success event when a status request makes no change. Do not record a success event before the database mutation has succeeded.

Actor ID, actor username and IP address are passed from the controller into the service. The controller should use the authenticated `CustomUserDetails` principal and `request.getRemoteAddr()` unless a trusted proxy is configured.

## Authentication and token events

The auth lifecycle should record at least:

- `LOGIN_SUCCESS`
- `LOGIN_FAILED`
- `REFRESH_TOKEN_ISSUED`
- `REFRESH_TOKEN_ROTATED`
- `REFRESH_TOKEN_REVOKED`
- relevant logout outcome, without recording token contents

For unauthenticated failures, actor user ID may be null; store a safe username/login identifier snapshot only if appropriate. Avoid creating an account-enumeration side channel through response differences.

## Transaction semantics

For successful business operations (for example user creation/deactivation), write the audit row in the **same transaction** as the business mutation. If the business transaction rolls back, its success audit row should roll back too.

A separate `REQUIRES_NEW` transaction is appropriate for events that must survive a failed operation, such as failed login attempts. Do not use `REQUIRES_NEW` indiscriminately for successful mutations: it can preserve an audit row even if the business operation later rolls back, falsely implying success.

Define the `AuditLogService` API/transaction behavior explicitly. If it has one method using `REQUIRES_NEW`, split it into clearly named methods (for example, current-transaction success recording and independent failure-attempt recording) rather than hiding different semantics behind one ambiguous `record()` method.

## Never audit or log

- raw passwords or temporary passwords
- password hashes
- raw JWT access tokens
- raw refresh tokens or their hashes
- OTP values
- session cookies or Authorization headers
- patient clinical details or prescription contents
- unnecessary sensitive personal information

Audit details should contain concise metadata, such as the assigned role or a status transition, not request-body dumps.

## Additional events to add as modules arrive

- patient record created/updated/viewed where clinically/security relevant
- consent granted/withdrawn
- appointment created/cancelled/rescheduled/check-in
- queue changes
- consultation and prescription lifecycle events
- dispensing and stock adjustments
- prescription delivery requested/sent/failed/status callbacks
- admin changes to security/system configuration

Use stable action names and document them. Avoid dumping entire entity objects into `details`.

## Audit integrity and access

- Restrict audit-log read APIs to authorized roles (initially ADMIN as specified).
- Paginate audit queries and bound page size.
- Consider append-only behavior at the application/database permission level.
- Do not expose audit details containing sensitive data to unauthorized users.
- Record audit-log access itself if the audit-log viewer is considered sensitive.
