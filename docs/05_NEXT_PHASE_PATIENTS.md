# 05 — Next Phase: Patient Management

## Why this is next

The foundation/authentication/admin layer is the prerequisite for internal clinic workflows. Patient management is the next bounded domain. Appointment booking, queue, consultation, prescription and inventory should build on a stable patient identity and consent model.

Do not start appointment booking in this phase. Keep this phase focused on patient records and patient identity/consent. Do not add WhatsApp booking.

## Scope

### In scope

1. Patient entity and persistence.
2. Patient create, read, update and search workflows for authorized clinic staff.
3. Patient identity fields required by the clinic; keep the data-minimization principle.
4. Patient phone number is not unique; multiple family members can share one number.
5. Search behavior that supports name and phone lookup without assuming phone uniquely identifies a person.
6. Patient consent model for the relevant processing/communications, with explicit purpose and timestamp.
7. Audit events for patient creation, update and sensitive record access.
8. Validation, pagination, authorization and integration tests.
9. API documentation and progress updates.

### Out of scope

- Public appointment booking.
- OTP challenge/verification and booking attempts.
- Queue management.
- Consultation notes.
- Prescriptions and dispensing.
- Inventory and medicine batches.
- WhatsApp booking, reminders or patient-initiated prescription requests.
- Broad patient portal features unless explicitly approved.

## Design work required before coding

The implementer must first inspect the clinic's actual intake requirements and propose the minimum patient fields. Do not invent a large medical-record schema.

At minimum, decide with the owner:

- patient display name and any required legal name
- date of birth or age policy (prefer date of birth only if genuinely needed)
- sex/gender fields only if clinically or operationally necessary
- one or more contact numbers and whether a number is shared
- address only if needed
- emergency contact only if needed
- consent purposes and capture method
- how duplicate patient records are detected and merged safely

Do not use phone number as a unique identifier. Do not automatically merge records based only on matching phone numbers or names.

## Suggested implementation sequence

1. **Repository reconnaissance**
   - Inspect current package layout, existing DTO conventions, exception handling, `ApiResponse<T>`, migrations and audit APIs.
   - Confirm the current auth principal and role authorization patterns.
   - Confirm the migration baseline and actual database state.
2. **Patient data model**
   - Draft entity fields, constraints, indexes and relationships.
   - Draft consent representation and lifecycle.
   - Review with owner before migration.
3. **Flyway migration**
   - Add a new versioned migration; never edit an applied migration.
   - Add patient and consent tables only after model approval.
   - Include indexes and constraints based on real lookup paths.
4. **DTOs and validation**
   - Create request/response DTOs.
   - Validate lengths, formats and required fields.
   - Do not expose persistence entities directly.
5. **Repository and service**
   - Implement create, get-by-ID, update and paginated search.
   - Apply duplicate-warning behavior without treating phone as unique.
   - Use transactions around writes.
6. **Controller and authorization**
   - Add narrowly scoped internal endpoints.
   - Define role matrix for ADMIN, DOCTOR and STAFF before endpoint annotations.
   - No public patient CRUD endpoints in this phase.
7. **Auditing**
   - Record patient create/update and sensitive read events as decided.
   - Keep audit details minimal; do not include clinical notes or full patient payloads.
   - Use same-transaction audit writes for successful operations.
8. **Tests**
   - Unit tests for service rules and validation.
   - PostgreSQL integration tests using Testcontainers for constraints, search, pagination and migration.
   - Authorization tests proving anonymous users are rejected and role restrictions work.
   - Explicit test proving two patients can share the same phone number.
9. **Documentation**
   - Update API docs, `PROGRESS.md`, `DECISIONS.md` and this phase plan.
   - Record exact endpoints, migration version, tests written and tests actually run.

## Endpoint shape — proposal only

Do not treat these paths as approved until checked against the project's existing API naming:

- `POST /api/v1/patients`
- `GET /api/v1/patients/{patientId}`
- `GET /api/v1/patients` (paginated search)
- `PATCH /api/v1/patients/{patientId}`

Do not expose patient deletion by default. If deletion is required, first decide retention, legal and audit requirements; soft-deactivation or restricted archival may be more appropriate.

## Acceptance criteria

This phase can be marked `COMPLETED` only when:

- [ ] Patient fields and consent purposes are approved by the owner.
- [ ] Migration applies to a clean PostgreSQL database.
- [ ] Migration upgrades the previous supported schema without data loss.
- [ ] Hibernate validation passes.
- [ ] Authorized staff can create, view, update and search patients.
- [ ] Role matrix is enforced at the API/service boundary.
- [ ] Two patients can share one phone number.
- [ ] Duplicate matching does not merge records automatically.
- [ ] Validation and pagination limits are enforced.
- [ ] Required patient audit events are persisted transactionally.
- [ ] Tests are written and the agreed test suite has actually been run.
- [ ] API and progress documentation match the implementation.

## Stop conditions

Stop and ask the owner rather than guessing if:
- the clinic has not confirmed which patient fields are actually required;
- consent purposes or retention expectations are unclear;
- the existing schema/migration history conflicts with this plan;
- a requested feature expands into appointments, clinical records or messaging.
