# 00 — Foundation and Project Baseline

## Purpose

This plan records the foundation work that the owner considers Phase 1 / the project foundation. It is the baseline for all subsequent implementation phases.

## Project scope

A single-clinic Ayurvedic clinic management system. Initial release supports one clinic and one doctor. The goal is a secure, maintainable production MVP—not a speculative enterprise platform.

## Technology baseline

- Java 21.
- Spring Boot: project documentation previously specified 4.2.0; verify actual `pom.xml`.
- PostgreSQL: project documentation previously specified 17; verify actual Docker image.
- Flyway owns DDL.
- Hibernate `ddl-auto: validate`.
- `spring.jpa.open-in-view=false`.
- Docker Compose for local app + PostgreSQL.
- JUnit 5, Mockito and PostgreSQL Testcontainers are the intended test stack.
- Layered modular monolith under `com.clinic`.

## Foundation deliverables

- Spring Boot project and package root `com.clinic`.
- Local/test/production configuration profiles.
- PostgreSQL connectivity and Flyway migration location.
- Dockerfile and Docker Compose for app and PostgreSQL, with persistent database volume and health checks.
- Central `ApiResponse<T>` response contract and centralized exception handling.
- Request validation conventions.
- Structured logging with sensitive-data redaction.
- Springdoc/OpenAPI configuration.
- Health/readiness endpoints.
- Test dependencies and test conventions.
- CI plan for formatting/static analysis and dependency vulnerability scanning.

## Foundation configuration decisions

- Hibernate schema mode is `validate`; Flyway is the only schema migration mechanism.
- Open Session in View is disabled.
- Persist timestamps in UTC; clinic-facing scheduling uses `Asia/Kolkata`.
- Do not expose actuator details or API docs publicly in production.
- Do not commit database credentials, JWT secrets, Twilio credentials or bootstrap passwords.

## Current status

The owner stated the foundation phase is done. Earlier documentation recorded source as authored but Docker build, Flyway startup, application health and tests as not verified. Therefore:

- Foundation source: `IMPLEMENTED` (owner-reported; inspect repository).
- Docker build/startup: verification evidence not recorded here.
- Flyway migration against clean database: verification evidence not recorded here.
- Test execution: not claimed.
- Do not rewrite the foundation merely to make the docs look complete. Inspect and fix concrete gaps only.

## Product decisions that apply to every phase

- Single clinic; one doctor for initial release.
- Appointment slots are 20 minutes; exactly one booking per slot.
- Public booking only for today and tomorrow in `Asia/Kolkata`.
- Booking confirmation is not queue entry. Queue activation happens at check-in.
- Walk-ins are managed by clinic staff/doctor.
- Patient phone number is not unique; family members may share a number.
- WhatsApp is limited to doctor-initiated prescription delivery. It is not an appointment-booking channel and no automatic reminder scope is included.
- Prescription creation/finalization and dispensing are separate workflows.
- Finalized prescriptions are immutable; corrections use an amendment/version strategy.
- Inventory is batch-aware, must not go negative, uses FEFO where applicable and supports partial dispensing.
- No public account registration. ADMIN creates DOCTOR/STAFF accounts.
- The initial ADMIN is bootstrapped from environment configuration.
- Backend authorization is mandatory. Frontend subdomains are not security boundaries.

## Handoff to Phase 01

Before continuing, inspect the actual foundation and verify:
1. package layout and build file;
2. Flyway migration history and current schema;
3. profile-specific configuration;
4. Docker Compose and health checks;
5. API response/error conventions;
6. security dependencies and existing code.

Do not infer that the old V1 migration is safe to edit. Check whether it has been applied anywhere.
