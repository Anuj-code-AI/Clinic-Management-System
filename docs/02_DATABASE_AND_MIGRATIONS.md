# 02 — Database Design and Flyway Migration Rules

## General rules

- PostgreSQL is the relational source of truth.
- Flyway owns all DDL.
- Hibernate uses `ddl-auto: validate`; it must not create or update schema.
- `open-in-view=false`.
- Use UUID identifiers for the current core entities.
- Store timestamps consistently (UTC in persistence; convert using clinic timezone at API/business boundaries).
- Add indexes for actual query patterns and foreign keys.
- Keep constraints in the database as well as validation in Java.

## Current core tables

### `users`

Expected current columns:

- `id UUID PRIMARY KEY`
- `user_name VARCHAR(120) NOT NULL`
- `email VARCHAR(160) NOT NULL UNIQUE`
- `password_hash VARCHAR(100) NOT NULL`
- `role VARCHAR(20) NOT NULL`
- `is_active BOOLEAN NOT NULL DEFAULT TRUE`
- `created_at TIMESTAMPTZ NOT NULL`
- `updated_at TIMESTAMPTZ NOT NULL`

Expected role constraint:

```sql
CHECK (role IN ('ADMIN', 'DOCTOR', 'STAFF'))
```

Confirm the actual column names and username uniqueness requirements in the repository migration and entity before changing anything. The current entity maps Java `username` to `user_name`.

### `refresh_tokens`

Expected columns:

- `id UUID PRIMARY KEY`
- `user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE`
- `token_hash VARCHAR(64) NOT NULL UNIQUE`
- `expires_at TIMESTAMPTZ NOT NULL`
- `revoked_at TIMESTAMPTZ NULL`
- `created_at TIMESTAMPTZ NOT NULL`

Expected indexes include user ID and expiry. The raw refresh token must never be stored.

### `audit_logs`

Expected columns:

- `id UUID PRIMARY KEY`
- `actor_user_id UUID NULL` — intentionally no FK to users.
- `actor_username VARCHAR(60) NULL`
- `action VARCHAR(80) NOT NULL`
- `entity_type VARCHAR(80) NULL`
- `entity_id VARCHAR(80) NULL`
- `ip_address VARCHAR(64) NULL`
- `details TEXT NULL`
- `created_at TIMESTAMPTZ NOT NULL`

Indexes should support actor, timestamp and action queries.

## Role entity removal — migration warning

Older documentation described `roles` and `user_roles`. That design is superseded by a Java enum stored in `users.role`.

Before writing or changing migrations:

1. Inspect every migration file and `flyway_schema_history` in the actual database.
2. Determine whether the old V1 has ever been applied to any persistent/shared environment.
3. If an old migration has been applied, **do not edit it**. Add a new migration that safely migrates existing role assignments into `users.role`, then removes obsolete role tables/constraints only after validating the data.
4. If the migration has never been applied anywhere and is still local/unreleased, it may be possible to revise it, but coordinate with the owner and preserve a reproducible clean database setup.
5. Do not assume a table can be dropped safely. Check whether every user has exactly one valid role and handle unknown/multiple role assignments explicitly.

The exact SQL migration depends on the actual old schema and must be written only after inspecting it. Do not fabricate a migration based solely on this handoff.

## Future tables — create in their owning phase

Do not create speculative tables before the owning module is designed. Expected future areas include:

- patients and patient consents
- appointment booking, booking attempts, OTP challenges, doctor availability and blocked slots
- queue entries
- consultations
- prescriptions and prescription items
- medicines, medicine batches, stock transactions, dispensing records and dispensing items
- prescription deliveries, notification jobs and outbox events
- idempotency records and system configuration

Patient phone number is not unique.

## Migration acceptance

For each migration:

- It applies to a clean database.
- It upgrades a database at the previous supported version.
- Flyway records it in `flyway_schema_history`.
- Entity mappings pass Hibernate validation.
- Constraints and indexes are verified.
- Existing data is preserved or migrated intentionally.
