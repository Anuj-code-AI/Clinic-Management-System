# 02 — Doctor Dashboard, Patient Records and History

## Goal

Create the patient identity foundation and the doctor's internal patient workflow. This phase gives later booking, queue and consultation modules a stable patient record.

## Scope

- Patient entity and migration.
- Patient create, view, update and search.
- Patient contact data with shared-phone support.
- Patient consent representation for approved purposes.
- Doctor-facing patient list/search and patient detail view.
- Patient history foundation, limited to the data model and records actually required by the clinic at this stage.
- Audit events for patient creation, updates and sensitive reads.
- Role-based access for ADMIN, DOCTOR and STAFF.
- DTO validation, pagination and API documentation.

## Explicit exclusions

- Public appointment booking and OTP.
- Queue and walk-in management.
- Consultation/prescription workflow.
- Inventory and dispensing.
- WhatsApp booking, reminders or patient-initiated prescription requests.
- Large medical-record schema invented without clinic requirements.

## Design decisions required before migration

Confirm with the clinic/owner which patient fields are actually required:
- patient name and whether a separate legal name is needed;
- date of birth or age policy;
- sex/gender only if clinically/operationally necessary;
- one or more contact numbers and how shared numbers are represented;
- address/emergency contact only if needed;
- consent purposes, capture method, timestamp and withdrawal behavior;
- minimum patient history fields needed by the doctor.

Do not make phone unique. Do not auto-merge records based on matching phone or name. Use a duplicate warning/review workflow if required.

## Implementation order

1. Inspect existing API/DTO/error/audit conventions and current schema.
2. Gather/confirm required patient fields and consent purposes.
3. Design patient and consent entities, constraints and indexes.
4. Add a new Flyway migration; never edit an applied migration.
5. Add request/response DTOs and validation.
6. Implement repository queries for ID lookup and paginated name/phone search.
7. Implement service methods and role rules.
8. Implement controller endpoints.
9. Add audit events and privacy-safe details.
10. Add tests, API docs and progress update.

## Proposed API shape — confirm against repository conventions

- `POST /api/v1/patients`
- `GET /api/v1/patients`
- `GET /api/v1/patients/{patientId}`
- `PATCH /api/v1/patients/{patientId}`

Use pagination and bounded page size for collection/search endpoints. Do not expose deletion by default; decide retention and archival requirements first.

## Audit actions

- `PATIENT_CREATED`
- `PATIENT_UPDATED`
- `PATIENT_VIEWED` for sensitive detail access where appropriate.
- `PATIENT_SEARCHED` only if policy requires tracking searches; avoid excessive noisy logs.

Do not store full patient payloads, clinical history or sensitive medical details in audit `details`.

## Tests to write

- Valid patient create/update.
- Validation failures.
- Patient lookup by ID.
- Paginated name/phone search.
- Two patients can share the same phone number.
- Matching phone/name does not auto-merge patients.
- Role access matrix.
- Audit events for required operations.
- Migration applies cleanly and Hibernate validates schema.

## Acceptance criteria

- [ ] Patient fields and consent purposes approved.
- [ ] Migration is versioned and safe for existing data.
- [ ] Authorized internal users can create, view, update and search patient records.
- [ ] Shared phone numbers are supported.
- [ ] Duplicate detection never silently merges records.
- [ ] Role authorization is enforced.
- [ ] Audit coverage is implemented.
- [ ] Tests are written and documented.
- [ ] API docs and progress updated.

## Dependency

Requires Phase 01 authentication and authorization. Phase 03 booking and Phase 04 queue depend on stable patient identity.
