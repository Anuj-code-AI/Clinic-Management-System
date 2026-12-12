# Database Design and Migration Rules

## Core tables

Current intended core tables:
- `users`: UUID, user_name, email, password_hash, role, is_active, created_at, updated_at.
- `refresh_tokens`: UUID, user_id FK to users with ON DELETE CASCADE, token_hash unique, expires_at, revoked_at, created_at.
- `audit_logs`: UUID, nullable actor_user_id snapshot (no FK), actor_username, action, entity_type, entity_id, ip_address, details, created_at.

Role is persisted as a string enum in `users.role`: ADMIN, DOCTOR, STAFF. The old roles/user_roles schema is superseded by the latest design.

## Future domain areas

Create tables only in the phase that owns the design:
- patients and patient consents;
- doctor availability, blocked slots, OTP challenges, booking attempts, appointments and idempotency;
- queue entries;
- consultations, prescriptions and prescription items;
- medicines, medicine batches, stock transactions, dispensing records/items;
- prescription deliveries, notification jobs and outbox events.

Patient phone number is not unique.

## Migration safety

1. Inspect all Flyway migration files and `flyway_schema_history`.
2. If a migration was applied in any persistent/shared environment, never edit it.
3. Add a new migration for schema evolution.
4. If old role tables were applied, inspect actual data and migrate role assignments to `users.role` before dropping old structures.
5. Do not invent migration SQL without inspecting the actual schema.
6. Verify clean install and upgrade path; verify Hibernate validation.
