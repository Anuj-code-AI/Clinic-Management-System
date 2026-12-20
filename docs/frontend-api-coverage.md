# Frontend API Coverage Matrix

Audited against all 15 REST controllers (46 existing endpoints) + 1 planned backend addition (`GET /api/v1/patients/{patientId}/prescriptions`).

Status legend:
- `implemented`: Integrated into the intended role UI with real API calls.
- `partially implemented`: Integrated in one authorized portal, missing in another authorized portal or missing full workflow.
- `missing`: Existing backend endpoint not yet integrated into any authorized UI.
- `intentionally backend-only`: Public signed link or server-to-server webhook; must NOT have a dashboard button.

## 1. Authentication

| Method + Path | Role / Access | Frontend Page / Module | UI Action / Workflow | Status | Notes |
|---|---|---|---|---|---|
| `POST /api/v1/auth/login` | Public | `auth.js` (`doctor`, `staff`, `admin`) | Sign-in form submission | implemented | Sets in-memory access token + HttpOnly `refreshToken` cookie. |
| `POST /api/v1/auth/refresh` | Public (refresh cookie) | `api-client.js` | Automatic token refresh on page load & 401 retry | implemented | Deduplicates concurrent refresh calls. |
| `POST /api/v1/auth/logout` | Public (refresh cookie) | `auth.js` | Sign out button & role mismatch cleanup | implemented | Clears in-memory token and `refreshToken` cookie. |
| `GET /api/v1/auth/me` | Authenticated | `auth.js` | Verify current user identity & role on portal load | implemented | Enforces portal role (`DOCTOR`, `STAFF`, `ADMIN`). |

## 2. Public Booking & OTP

| Method + Path | Role / Access | Frontend Page / Module | UI Action / Workflow | Status | Notes |
|---|---|---|---|---|---|
| `GET /api/v1/booking/availability` | Public | `landing.js` (`/`) | Load available appointment slots for selected date | implemented | Handles empty slots and validation errors. |
| `POST /api/v1/booking/otp/send` | Public | `landing.js` (`/`) | Send 8-digit WhatsApp OTP | implemented | Handles 429 rate-limit and resend cooldown. |
| `POST /api/v1/booking/otp/verify` | Public | `landing.js` (`/`) | Verify 8-digit OTP challenge | implemented | Unlocks booking submission. |
| `POST /api/v1/booking` | Public | `landing.js` (`/`) | Submit appointment booking | implemented | Handles 400 validation and 409 slot conflict. |

## 3. Queue & Walk-ins

| Method + Path | Role / Access | Frontend Page / Module | UI Action / Workflow | Status | Notes |
|---|---|---|---|---|---|
| `GET /api/v1/queue` | `DOCTOR`, `STAFF` | `doctor.js`, `staff.js` | Load & filter daily queue (date, status, source, search) | implemented | Paginated; polled while tab is visible. |
| `PATCH /api/v1/queue/{id}/check-in` | `DOCTOR`, `STAFF` | `doctor.js`, `staff.js` | Check in `RESERVED` appointment to `WAITING` | implemented | Contextual button on reserved entries. |
| `PATCH /api/v1/queue/{id}/start` | `DOCTOR` | `doctor.js` | Start consultation (`WAITING`/`SKIPPED` -> `IN_CONSULTATION`) | implemented | Doctor-only. |
| `PATCH /api/v1/queue/{id}/complete` | `DOCTOR` | `doctor.js` | Complete consultation (`IN_CONSULTATION` -> `COMPLETED`) | implemented | Doctor-only. |
| `PATCH /api/v1/queue/{id}/skip` | `DOCTOR`, `STAFF` | `doctor.js`, `staff.js` | Skip `WAITING` patient | implemented | Contextual button. |
| `PATCH /api/v1/queue/{id}/cancel` | `DOCTOR`, `STAFF` | `doctor.js`, `staff.js` | Cancel queue entry with reason | implemented | Uses cancel reason modal. |
| `GET /api/v1/queue-counters/{queueDate}` | `DOCTOR`, `STAFF` | `doctor.js`, `staff.js` | Display last allocated daily token number | implemented | Shown in Doctor & Staff KPI strips. |
| `POST /api/v1/walk-ins` | `DOCTOR`, `STAFF` | `staff.js` | Register walk-in (existing or new patient) | implemented | Staff front-desk primary workflow. |

## 4. Patients & Consent

| Method + Path | Role / Access | Frontend Page / Module | UI Action / Workflow | Status | Notes |
|---|---|---|---|---|---|
| `GET /api/v1/patients` | `DOCTOR`, `STAFF`, `ADMIN` | `doctor.js`, `staff.js` | Search & paginate patient directory | implemented | Supports `search` and `active` filter. |
| `POST /api/v1/patients` | `DOCTOR`, `STAFF`, `ADMIN` | `doctor.js`, `staff.js` | Register new patient | implemented | Integrated in both Staff and Doctor. |
| `GET /api/v1/patients/{patientId}` | `DOCTOR`, `STAFF`, `ADMIN` | `doctor.js`, `staff.js` | View patient details | implemented | Used in consultation & patient detail. |
| `PATCH /api/v1/patients/{patientId}` | `DOCTOR`, `STAFF`, `ADMIN` | `doctor.js`, `staff.js` | Edit patient details | implemented | Integrated in both Staff and Doctor. |
| `PATCH /api/v1/patients/{patientId}/deactivate` | `DOCTOR`, `ADMIN` | `doctor.js`, `admin.js` | Deactivate patient record | implemented | Integrated with in-app confirmation modal. |
| `PATCH /api/v1/patients/{patientId}/activate` | `ADMIN` | `admin.js` | Reactivate deactivated patient record | implemented | Integrated in Admin Patient Activation tab. |
| `POST /api/v1/patients/{patientId}/consents` | `DOCTOR`, `STAFF`, `ADMIN` | `doctor.js`, `staff.js` | Record patient consent (`DATA_PROCESSING`, `WHATSAPP_PRESCRIPTION_DELIVERY`, `TESTIMONIAL_PUBLICATION`) | implemented | Integrated in both Doctor & Staff. |
| `GET /api/v1/patients/{patientId}/consents` | `DOCTOR`, `STAFF`, `ADMIN` | `doctor.js`, `staff.js` | View full consent audit history | implemented | Integrated in both Staff & Doctor patient records. |
| `GET /api/v1/patients/{patientId}/consents/current` | `DOCTOR`, `STAFF`, `ADMIN` | `doctor.js`, `staff.js` | View current effective consent per type | implemented | Checked before WhatsApp prescription delivery. |

## 5. Doctor Availability

| Method + Path | Role / Access | Frontend Page / Module | UI Action / Workflow | Status | Notes |
|---|---|---|---|---|---|
| `GET /api/v1/doctor-availability` | `DOCTOR`, `STAFF` | `doctor.js` | List weekly availability slots | implemented | Shown in Doctor Availability section. |
| `GET /api/v1/doctor-availability/{id}` | `DOCTOR`, `STAFF` | `doctor.js` | Load single availability slot for editing | implemented | Used when clicking Edit on an availability window. |
| `POST /api/v1/doctor-availability` | `DOCTOR`, `STAFF` | `doctor.js` | Create weekly availability slot | implemented | — |
| `PUT /api/v1/doctor-availability/{id}` | `DOCTOR`, `STAFF` | `doctor.js` | Edit existing availability slot (day/start/end) | implemented | Integrated in Doctor Availability UI. |
| `PATCH /api/v1/doctor-availability/{id}/active` | `DOCTOR`, `STAFF` | `doctor.js` | Activate / deactivate availability slot | implemented | — |
| `DELETE /api/v1/doctor-availability/{id}` | `DOCTOR`, `STAFF` | `doctor.js` | Delete availability slot | implemented | — |

## 6. Prescriptions & Delivery

| Method + Path | Role / Access | Frontend Page / Module | UI Action / Workflow | Status | Notes |
|---|---|---|---|---|---|
| `POST /api/v1/prescriptions` | `DOCTOR` | `doctor.js` | Create draft prescription for active queue entry | implemented | — |
| `GET /api/v1/prescriptions/{id}` | `DOCTOR` | `doctor.js` | View full prescription details by ID | implemented | Used in Doctor read-only prescription history modal. |
| `GET /api/v1/prescriptions/queue-entry/{queueEntryId}` | `DOCTOR` | `doctor.js` | Load prescription for active consultation queue entry | implemented | — |
| `POST /api/v1/prescriptions/{id}/items` | `DOCTOR` | `doctor.js` | Add medicine item to draft prescription | implemented | — |
| `DELETE /api/v1/prescriptions/{id}/items/{itemId}` | `DOCTOR` | `doctor.js` | Remove medicine item from draft prescription | implemented | — |
| `PATCH /api/v1/prescriptions/{id}/finalize` | `DOCTOR` | `doctor.js` | Finalize draft prescription (locks editing) | implemented | — |
| `PATCH /api/v1/prescriptions/{id}/void` | `DOCTOR` | `doctor.js` | Void finalized prescription | implemented | — |
| `POST /api/v1/prescriptions/{id}/send-whatsapp` | `DOCTOR` | `doctor.js` | Queue finalized prescription for WhatsApp delivery | implemented | Requires granted `WHATSAPP_PRESCRIPTION_DELIVERY` consent. |
| `GET /api/v1/prescriptions/{id}/delivery-status` | `DOCTOR` | `doctor.js` | Check latest WhatsApp outbox delivery status | implemented | — |
| `GET /api/v1/patients/{patientId}/prescriptions` | `DOCTOR` | `doctor.js` | Paginated patient prescription history (newest first) | implemented | Implemented in `PatientPrescriptionController`, `doctor.js` consultation & patient record. |

## 7. Admin

| Method + Path | Role / Access | Frontend Page / Module | UI Action / Workflow | Status | Notes |
|---|---|---|---|---|---|
| `GET /api/v1/admin/users` | `ADMIN` | `admin.js` | List all internal users | implemented | — |
| `POST /api/v1/admin/users` | `ADMIN` | `admin.js` | Create user & display one-time temporary password | implemented | — |
| `PATCH /api/v1/admin/users/{id}/active` | `ADMIN` | `admin.js` | Activate / deactivate user | implemented | — |
| `GET /api/v1/admin/audit-logs` | `ADMIN` | `admin.js` | Paginated audit log viewer | implemented | Can add client-side/readable filters & pauseable refresh polish. |

## 8. Public / Backend-Only

| Method + Path | Role / Access | Frontend Page / Module | UI Action / Workflow | Status | Notes |
|---|---|---|---|---|---|
| `GET /public/prescriptions/{id}/pdf` | Public (HMAC `expires` + `signature`) | None | Signed PDF download link sent to patient via WhatsApp | intentionally backend-only | Generated by backend outbox worker. |
| `POST /api/v1/webhooks/twilio/whatsapp` | Public (`X-Twilio-Signature` HMAC) | None | Twilio delivery status callback | intentionally backend-only | Server-to-server webhook (`application/x-www-form-urlencoded`). |
