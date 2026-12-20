# Frontend Implementation Progress

Specification used: [docs/frontend.md](frontend.md) (`frontend-updated.md` was not present in the workspace; `docs/frontend.md` contains the owner-approved implementation boundaries).

## Feature Status

| Slice | Status | Notes |
|---|---|---|
| 1. Existing frontend inspection | DONE | Inspected `landing-page.html`, `style.css`, `script.js`, `PageController.java`, `SecurityConfig.java`, `WebConfig.java`, `pom.xml`. |
| 2. Shared API client & authentication | DONE | Implemented `core/time.js` (`window.ClinicTime` centralized clinic timezone/date/time utility), `api-client.js` (in-memory token, concurrent 401 refresh deduplication, delegating time helpers), and `auth.js` (`login`, `logout`, `initPortalAuth`, role verification). |
| 3. Page routes & role guards | DONE | Updated `PageController.java` (`/`, `/doctor`, `/staff`, `/admin`) and `SecurityConfig.java` (removed public page routes from `DOCS` deny list, permitted GET page routes and `/css/**`, `/js/**`). |
| 4. Public booking & OTP (`/`) | DONE | Integrated `GET /api/v1/booking/availability`, `POST /api/v1/booking/otp/send`, `POST /api/v1/booking/otp/verify` (8 digits), and `POST /api/v1/booking`. Removed simulated OTP, fake toast, and localStorage session. |
| 5. Staff dashboard (`/staff`) | DONE | Implemented login gate (`STAFF`), queue polling & actions (`check-in`, `skip`, `cancel`), walk-in registration (existing & new patient), patient search/create/update, and consent recording/history. |
| 6. Doctor dashboard (`/doctor`) | DONE | Implemented login gate (`DOCTOR`), queue polling & consultation actions (`start`, `complete`, `check-in`, `skip`, `cancel`), prescription draft/items/finalize/void, consent & WhatsApp delivery status, patient lookup, and doctor availability. |
| 7. Admin dashboard (`/admin`) | DONE | Implemented login gate (`ADMIN`), user list/create/activate/deactivate (one-time temporary password reveal), and paginated audit log viewer with pauseable 8s polling. |
| 8. Verification & polish | DONE (compile) | `mvn compile` succeeded (`BUILD SUCCESS`). Live browser E2E against a running PostgreSQL/backend instance NOT RUN. |

## Files Inspected

- `src/main/resources/templates/landing-page.html`, `src/main/resources/static/css/style.css`, `src/main/resources/static/js/script.js`
- `src/main/java/com/clinic/controller/PageController.java`, `src/main/java/com/clinic/config/SecurityConfig.java`, `src/main/java/com/clinic/config/WebConfig.java`, `pom.xml`
- `src/main/java/com/clinic/controller/AuthController.java`, `AuthResponse.java`, `GlobalExceptionHandler.java`, `ApiResponse.java`
- `BookingAvailabilityController.java`, `PublicBookingController.java`, `BookingRequest.java`, `AvailableSlotsResponse.java`, `AvailableSlotResponse.java`, `BookingResponse.java`, `Gender.java`, `BookingOtpController.java`, `SendOtpRequest.java`, `VerifyOtpRequest.java`, `SendOtpResponse.java`
- `QueueController.java`, `QueueEntryResponse.java`, `QueueStatus.java`, `PatientController.java`, `PatientResponse.java`, `WalkInController.java`, `WalkInRequest.java`, `WalkInResponse.java`, `PatientConsentController.java`, `RecordConsentRequest.java`, `PatientConsentResponse.java`, `ConsentType.java`
- `PrescriptionController.java`, `PrescriptionResponse.java`, `CreatePrescriptionRequest.java`, `AddPrescriptionItemRequest.java`, `PrescriptionDeliveryStatusResponse.java`, `DoctorAvailabilityController.java`, `DoctorAvailabilityRequest.java`, `DoctorAvailabilityResponse.java`
- `AdminUserController.java`, `AdminAuditController.java`, `CreateUser.java`, `CreatedUser.java`, `UserSummary.java`, `AuditLog.java`

## Files Created or Modified

- Modified (backend allowlist):
  - `src/main/java/com/clinic/controller/PageController.java`
  - `src/main/java/com/clinic/config/SecurityConfig.java`
- Modified (frontend):
  - `src/main/resources/templates/landing-page.html`
  - `src/main/resources/static/css/style.css`
- Created (frontend):
  - `src/main/resources/templates/staff.html`
  - `src/main/resources/templates/doctor.html`
  - `src/main/resources/templates/admin.html`
  - `src/main/resources/static/css/portal.css`
  - `src/main/resources/static/js/api-client.js`
  - `src/main/resources/static/js/auth.js`
  - `src/main/resources/static/js/landing.js`
  - `src/main/resources/static/js/staff.js`
  - `src/main/resources/static/js/doctor.js`
  - `src/main/resources/static/js/admin.js`
- Removed:
  - `src/main/resources/static/js/script.js` (legacy simulated booking/OTP script)

## Remaining / Not Run

- Live end-to-end manual browser verification against a running Spring Boot + PostgreSQL instance has NOT been run in this session.


---

## API Contract Audit & Portal Completion (2026-12-21)

Specification used: [docs/antigravity-clinic-api-frontend-task.md](antigravity-clinic-api-frontend-task.md).

| Slice | Status | Notes |
|---|---|---|
| 1. Targeted API, DTO, & security audit | DONE | Audited all 15 REST controllers (46 existing endpoints), DTOs, enums, `ApiResponse<T>`, `GlobalExceptionHandler`, and `SecurityConfig`. |
| 2. OpenAPI mismatch & schema correction | DONE | Updated `docs/openapi.json` (40 paths, 47 operations, 38 schemas) with `ApiResponse<T>` envelopes, `Page*` schemas, `DailyQueueCounterResponse`, `AuditLog`, `AvailableSlotResponse`, `UpdatePatientRequest`, cookie/webhook headers, and accurate enums. |
| 3. Frontend API coverage matrix | DONE | Created [docs/frontend-api-coverage.md](frontend-api-coverage.md) classifying all 47 operations. |
| 4. Patient prescription-history backend | DONE | Added `GET /api/v1/patients/{patientId}/prescriptions` (`DOCTOR`-only, paginated, newest first) via `PatientPrescriptionController`, `PrescriptionService`, and `PrescriptionRepository`. |
| 5. Doctor patient-history UI | DONE | Added paginated prescription history + read-only Full Rx modal (`GET /api/v1/prescriptions/{id}`) in both Doctor Patients & History and Consultation context. |
| 6. Missing role-appropriate API integrations | DONE | Integrated `GET /api/v1/queue-counters/{queueDate}`, `GET /api/v1/patients/{patientId}/consents` (Doctor), `POST/PATCH /api/v1/patients` (Doctor), `PATCH /api/v1/patients/{patientId}/deactivate` (Doctor & Admin), `PATCH /api/v1/patients/{patientId}/activate` (Admin), and `GET/PUT /api/v1/doctor-availability/{id}` (Doctor). |
| 7. Doctor clinical workspace redesign | DONE | Added sidebar navigation shell, daily KPI strip, in-app confirmation modal, and spacious consultation + history workspace. |
| 8. Staff & Admin dashboard improvements | DONE | Upgraded `staff.html`/`staff.js` and `admin.html`/`admin.js` to shared workspace shell, KPI strips, and Admin Patient Activation tab. |
| 9. Static verification & tests | DONE (static) | Verified `docs/openapi.json` JSON + `$ref` integrity, `node --check` on `doctor.js`/`staff.js`/`admin.js`, and HTML ID vs JS `getElementById` matching. |

### Files Created or Modified (2026-12-21)

- **Backend**:
  - Created `src/main/java/com/clinic/prescription/controller/PatientPrescriptionController.java`
  - Modified `src/main/java/com/clinic/prescription/repository/PrescriptionRepository.java`
  - Modified `src/main/java/com/clinic/prescription/service/PrescriptionService.java`
  - Modified `src/main/java/com/clinic/prescription/service/PrescriptionServiceImpl.java`
- **Tests (written, NOT executed)**:
  - Created `src/test/java/com/clinic/prescription/service/PatientPrescriptionHistoryServiceTest.java`
- **Frontend**:
  - Modified `src/main/resources/static/css/portal.css`
  - Modified `src/main/resources/templates/doctor.html` & `src/main/resources/static/js/doctor.js`
  - Modified `src/main/resources/templates/staff.html` & `src/main/resources/static/js/staff.js`
  - Modified `src/main/resources/templates/admin.html` & `src/main/resources/static/js/admin.js`
- **Documentation**:
  - Modified `docs/openapi.json`
  - Created `docs/frontend-api-coverage.md`
  - Updated `docs/frontend-progress.md`

### Known Issues & Remaining Tasks

- Maven build/test suite (`mvn test`) and live browser E2E against PostgreSQL were **not executed** per project working rules.
- `PatientPrescriptionHistoryServiceTest` should be run with `mvn test` once authorized.
