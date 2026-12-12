# 00 — Handoff and Project Context

## Product

A single-clinic management system for an Ayurvedic treatment clinic. The target is a secure, maintainable production MVP, not a collection of speculative features and not a microservices system.

The backend is the primary engineering focus. The system will eventually support internal clinic operations, public appointment booking, patient records, queue/consultation, prescriptions, inventory/dispensing and doctor-initiated prescription delivery.

## Confirmed product decisions

- One clinic and one doctor for the initial release.
- Appointment slot duration: 20 minutes.
- Exactly one appointment can occupy a slot.
- Public appointment booking is limited to today and tomorrow, using the clinic timezone (`Asia/Kolkata`).
- Booking confirmation and queue entry are separate concepts. A booking does not automatically place a patient in the active queue; check-in does.
- Walk-in patients are handled by clinic staff/doctor. A booked patient's priority may expire after a configured grace period; this must not silently delete or cancel the booking.
- Patient phone number is **not unique**. Family members may share a phone number.
- WhatsApp is for doctor-initiated prescription delivery only. It is not the appointment-booking channel. Do not add WhatsApp booking or reminders unless the owner changes scope.
- Prescription creation/finalization and medicine dispensing are separate operations.
- Prescription items are structured data. A finalized prescription should be immutable; corrections should use an amendment/version strategy.
- Inventory should be batch-aware, prevent negative stock, and use FEFO (first-expiry, first-out) where appropriate. Partial dispensing is allowed.
- No public account registration. The ADMIN creates DOCTOR and STAFF accounts.
- Additional ADMIN creation is disabled through the current admin user-creation workflow. The initial admin is bootstrapped from environment configuration.
- Backend authorization is mandatory on protected APIs. Separate frontend subdomains are not a security boundary.

## Technology and architecture

- Java 21.
- Spring Boot version currently documented in the project as 4.2.0. Verify the actual `pom.xml` before changing versions.
- PostgreSQL 17 in the original foundation plan; verify the actual Docker image/runtime.
- Flyway owns schema changes.
- Hibernate `ddl-auto: validate`.
- `spring.jpa.open-in-view=false`.
- Docker Compose for local application + PostgreSQL development.
- Layered modular monolith. Do not introduce microservices without a compelling, approved reason.
- JWT access tokens and opaque refresh tokens.
- BCrypt password hashing.
- Generic `ApiResponse<T>` response contract.

## Current stopping point

The active work has been concentrated on the foundation, authentication, refresh-token lifecycle, admin user management and audit logging.

Recent design corrections that supersede the old documents:

1. `Role` is a Java enum (`ADMIN`, `DOCTOR`, `STAFF`) stored directly in `users.role`. The old `Role` entity, `RoleRepository`, `RoleSeeder`, `roles` table and `user_roles` join table are no longer the intended design.
2. `User` uses UUID identity, `username`, `email`, `passwordHash`, enum `role`, boolean `active` mapped to `is_active`, `createdAt` and `updatedAt`. It does not have `mustChangePassword`, `enabled`, `fullName`, or a role collection in the latest model described by the owner.
3. `RefreshToken` uses a protected no-args constructor. Services in other packages must not call `new RefreshToken()`. Use a public static factory such as `RefreshToken.create(user, tokenHash, expiresAt)` to construct a valid entity.
4. Admin service methods receive actor identity and client IP so mutations can be audited.
5. Admin user-list access is also audited as `USER_LIST_VIEWED`.
6. Audit records must not store raw passwords, password hashes, JWTs, refresh tokens, OTPs or patient clinical data.

## What is not established

The documents do not establish that the current repository has been built successfully, that migrations have run on the target database, or that tests have passed. The next developer must verify those facts from the repository and runtime. Do not infer completion from prior discussion.
