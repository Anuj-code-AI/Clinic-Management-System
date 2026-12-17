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
