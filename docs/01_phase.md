# 01 — Foundation, Database & Identity

## Goal
Establish the runnable Spring Boot backend foundation, database migration discipline, internal identity/authentication and administrative user management.

## Work completed / current baseline
- Spring Boot backend structured as a layered modular monolith under `com.clinic`.
- PostgreSQL and Docker Compose are part of the local runtime.
- Flyway is the schema authority; Hibernate validates mappings rather than creating/updating production schema.
- Base identity tables include users, refresh tokens and audit logs (confirm exact migration versions in the repository).
- Fixed roles: `ADMIN`, `DOCTOR`, `STAFF`; role is an enum/string value, not a dynamic Role entity.
- No public registration. Admin provisions doctor/staff accounts.
- JWT access token + opaque refresh token design; refresh token hash is persisted, not the raw token.
- Refresh cookie is scoped to auth endpoints and should use secure attributes in production.
- Audit records capture actor snapshots and safe event metadata.

## Key implementation rules
- `User` active state is represented by the current `active` / `is_active` model; do not reintroduce superseded `enabled` or `mustChangePassword` fields without an explicit decision.
- Refresh-token rotation must be atomic and replay-resistant. Re-check active user and current role from the database.
- `audit_logs.actor_user_id` should not FK to users, so audit history survives account deletion.
- User deactivation must revoke refresh tokens. Access-token revocation behaviour must be understood before production.
- Bootstrap initial admin only through controlled environment/configuration; never add public admin signup.
- Do not change applied migrations; add a forward migration.

## Phase 01 acceptance checklist
- [ ] Clean database migration succeeds.
- [ ] Hibernate schema validation succeeds.
- [ ] Admin can create/list/activate/deactivate internal users.
- [ ] Authentication, refresh rotation and logout behave correctly.
- [ ] Audit writes cover relevant successful and failed events with correct transaction semantics.
- [ ] Build and security checks are run and evidence recorded.

## Verification status
The project owner has reported the foundation/authentication work as implemented in prior project work. This document does not claim independent build, migration or security verification. Record actual evidence in the repository progress log.
