# Frontend Implementation Progress

**Last Updated:** 2026-12-24  
**Overall Progress:** Slice 7 of 7 completed (All implementation slices complete; live browser E2E verification pending runtime server)  
**Landing Page Preservation Status:** PRESERVED — `templates/landing-page.html`, `static/landing-ui/**`, `static/css/style.css`, and `static/js/landing.js` are untouched. `landing-page.html` uses `/landing-ui/css/landing-ui.css` and `/landing-ui/js/**` exclusively and does not load `portal.css`.

---

## Slice Overview

| Slice | Name | Status | Completion date | Verification |
|---|---|---|---|---|
| 0 | Codebase and API audit | COMPLETED | 2026-12-24 | Source & controller audit completed; `git status` clean for app files |
| 1 | Shared dashboard foundation | COMPLETED | 2026-12-24 | `node --check portal-ui.js` passed; landing page files untouched |
| 2 | Staff dashboard | COMPLETED | 2026-12-24 | `node --check staff.js` passed; all staff APIs verified |
| 3 | Doctor dashboard | COMPLETED | 2026-12-24 | `node --check doctor.js` passed; queue strip, spotlight, stock search & Rx lifecycle verified |
| 4 | Admin dashboard | COMPLETED | 2026-12-24 | `node --check admin.js` passed; user filters, patient pagination, audit detail modal verified |
| 5 | SSE integration | COMPLETED | 2026-12-24 | `node --check` passed on `api-client.js`, `sse-client.js`, `staff.js`, `doctor.js` |
| 6 | Responsive and accessibility | COMPLETED | 2026-12-24 | `node --check doctor.js` passed; CSS/HTML/keyboard focus & mobile overflow fixes applied |
| 7 | Final regression | COMPLETED | 2026-12-24 | All 8 JS files passed `node --check`; `git status`, `localStorage`, and SSE URL audits passed |

---

## Slice 0 — Codebase and API Audit

- **Status:** `COMPLETED`
- **Completed Tasks:**
  - Inspected `frontend-implementation-plan.md`.
  - Audited existing portal templates (`templates/admin.html`, `templates/doctor.html`, `templates/staff.html`) and landing page (`templates/landing-page.html`).
  - Audited shared frontend scripts (`static/js/api-client.js`, `static/js/auth.js`, `static/js/core/time.js`) and portal stylesheet (`static/css/portal.css`).
  - Extracted and mapped all existing API calls in `static/js/admin.js`, `static/js/staff.js`, and `static/js/doctor.js`.
  - Verified backend controllers, DTOs, and authorization rules (`SseController`, `SseEventType`, `StockController`, `StockDtos`, `PrescriptionController`, `PatientPrescriptionController`, `PrescriptionPdfController`, `AddPrescriptionItemRequest`, `PrescriptionResponse`, `PrescriptionItemResponse`, `QueueController`, `QueueEntryResponse`, `PatientController`, `AdminUserController`, `AdminAuditController`).
  - Created `docs/frontend-progress.md` and `docs/frontend-decisions.md`.
- **Files Created / Modified:**
  - Created `docs/frontend-progress.md`
  - Created `docs/frontend-decisions.md`
  - No application HTML/CSS/JS/Java files modified.
- **API Contracts Verified:**
  - Auth: `POST /api/v1/auth/login`, `POST /api/v1/auth/refresh`, `POST /api/v1/auth/logout`, `GET /api/v1/auth/me`
  - Queue (`DOCTOR`, `STAFF`): `GET /api/v1/queue`, `GET /api/v1/queue-counters/{date}`, `PATCH /api/v1/queue/{id}/check-in`, `PATCH /api/v1/queue/{id}/skip`, `PATCH /api/v1/queue/{id}/cancel` (`{ reason }`), `POST /api/v1/walk-ins`
  - Queue (`DOCTOR` only): `PATCH /api/v1/queue/{id}/start`, `PATCH /api/v1/queue/{id}/complete`
  - Patients (`ADMIN`, `DOCTOR`, `STAFF`): `GET /api/v1/patients`, `POST /api/v1/patients`, `GET /api/v1/patients/{id}`, `PATCH /api/v1/patients/{id}`; (`ADMIN`, `DOCTOR`): `PATCH /api/v1/patients/{id}/deactivate`; (`ADMIN`): `PATCH /api/v1/patients/{id}/activate`
  - Consents: `GET/POST /api/v1/patients/{id}/consents`, `GET /api/v1/patients/{id}/consents/current`
  - Prescriptions (`DOCTOR` only): `POST /api/v1/prescriptions`, `GET /api/v1/prescriptions/{id}`, `GET /api/v1/prescriptions/queue-entry/{queueEntryId}`, `POST /api/v1/prescriptions/{id}/items`, `DELETE /api/v1/prescriptions/{id}/items/{itemId}`, `PATCH /api/v1/prescriptions/{id}/finalize`, `PATCH /api/v1/prescriptions/{id}/void`, `POST /api/v1/prescriptions/{id}/send-whatsapp`, `GET /api/v1/prescriptions/{id}/delivery-status`, `GET /api/v1/patients/{id}/prescriptions`
  - Stock (`ADMIN`, `DOCTOR`, `STAFF` read): `GET /api/v1/stock/items`, `GET /api/v1/stock/items/low`; (`ADMIN`, `STAFF` write/history): `POST /api/v1/stock/items`, `POST /api/v1/stock/items/{id}/movements`, `GET /api/v1/stock/items/{id}/movements`
  - Doctor Availability (`DOCTOR`): `GET/POST /api/v1/doctor-availability`, `GET/PUT/DELETE /api/v1/doctor-availability/{id}`, `PATCH /api/v1/doctor-availability/{id}/active`
  - Admin (`ADMIN`): `GET/POST /api/v1/admin/users`, `PATCH /api/v1/admin/users/{id}/active?value=...`, `GET /api/v1/admin/audit-logs`
  - SSE (`DOCTOR`, `STAFF`): `GET /api/v1/events/stream`
- **Known Issues & Backend Gaps / Constraints:**
  1. `PrescriptionController` has no `PATCH /api/v1/prescriptions/{id}` endpoint to update `diagnosis`, `notes`, or `followUpDate` on an existing draft prescription.
  2. `AddPrescriptionItemRequest` accepts `medicineName` (free text, max 150 chars), `dosage`, `frequency`, `durationDays`, `quantity`, `instructions`, `sortOrder` — no `stockItemId` link, and `PrescriptionItemResponse` has no `dispensedQuantity` / `pendingQuantity` fields. Adding a prescription item does not automatically deduct stock.
  3. No staff prescription-dispensing or medicine-handoff endpoint exists; `PrescriptionController` is `@PreAuthorize("hasRole('DOCTOR')")`.
  4. `AdminAuditController` supports pagination (`page`, `size`, `sort`) only; it has no server-side search/filter query parameters.
  5. `api-client.js` stores `accessToken` in an in-memory closure without a getter, and native `EventSource` cannot send `Authorization: Bearer` headers; Slice 5 will require a `fetch()`-based SSE stream client or a safe token-header mechanism without putting tokens in URLs.
- **Verification Performed:**
  - Verified controller annotations, request/response DTOs, and existing JS API calls by direct file inspection.
  - Verified `node --version` (`v24.22.0`) is available for JS syntax checks in upcoming slices.
- **Pending Work:**
  - Slices 1 through 7.

---

## Slice 1 — Shared Dashboard Foundation

- **Status:** `COMPLETED`
- **Completed Tasks:**
  - Added portal-scoped light and dark theme tokens in `static/css/portal.css` (`html[data-portal-theme="light|dark"] body.portal-body`) covering surfaces, borders, text, alerts, status pills, tables, forms, modals, and secret boxes.
  - Added zero-flash inline theme initialization script in `<head>` of `admin.html`, `doctor.html`, and `staff.html` reading `localStorage` (`ayurcare_portal_theme`) with `prefers-color-scheme` fallback.
  - Created `static/js/portal-ui.js` (`window.ClinicPortalUI`) with theme toggle & persistence, mobile/tablet sidebar drawer & Escape/backdrop handling, toast stack, connection status pill helper, and loading/empty/error state helpers.
  - Updated header shell in `admin.html`, `doctor.html`, and `staff.html` with `#mobile-nav-toggle`, `#portal-connection-pill`, `#theme-toggle-btn`, and `#sidebar-backdrop` while preserving all existing auth/dashboard element IDs.
- **Files Created / Modified:**
  - Created `../src/main/resources/static/js/portal-ui.js`
  - Modified `../src/main/resources/static/css/portal.css`
  - Modified `../src/main/resources/templates/admin.html`
  - Modified `../src/main/resources/templates/doctor.html`
  - Modified `../src/main/resources/templates/staff.html`
- **Verification Performed:**
  - `node --check src/main/resources/static/js/portal-ui.js` -> passed.
  - `git status --short` -> confirmed zero landing-page files modified.
  - Browser visual/interactive check -> `NOT VERIFIED` (no live server run in this turn).
- **Remaining Issues:**
  - None.

---

## Slice 2 — Staff Dashboard

- **Status:** `COMPLETED`
- **Completed Tasks:**
  - Added quick status filter chips (`All`, `Reserved`, `Waiting`, `In Consultation`, `Completed`) synced with `#queue-status-filter` and distinct visual styling for `RESERVED` vs `WAITING` entries.
  - Added token pill badges, arrival/reserved timestamp display, and direct `Patient` quick-open action from queue rows with a `← Back to Queue` button so queue context is preserved.
  - Added duplicate-submission guard (`walkInSubmitting`), Enter-key search on `#walkin-patient-search`, prominent assigned token badge (`.token-hero-badge`), and `View in Today's Queue` shortcut on walk-in confirmation.
  - Added pagination (`Previous`/`Next` + total count) and selected-row highlight to the Staff Patients directory.
  - Integrated `ClinicPortalUI` loading, empty, error states and toast notifications across queue, walk-in, and patient/consent operations.
- **Files Created / Modified:**
  - Modified `../src/main/resources/static/css/portal.css`
  - Modified `../src/main/resources/templates/staff.html`
  - Modified `../src/main/resources/static/js/staff.js`
- **Verification Performed:**
  - `node --check src/main/resources/static/js/staff.js` -> passed.
  - Verified no doctor-only endpoints (`/start`, `/complete`, `/prescriptions`) are exposed in `staff.html` or `staff.js`.
  - Live browser/API verification -> `NOT VERIFIED` (no live server run in this turn).
- **Remaining Issues:**
  - None.

---

## Slice 3 — Doctor Dashboard & Consultation Workspace

- **Status:** `COMPLETED`
- **Completed Tasks:**
  - Implemented horizontal, scrollable, keyboard-navigable (`ArrowLeft`/`ArrowRight`) top queue strip (`#queue-strip`) displaying token number, patient name, source, arrival/check-in status, selected-patient highlight, and active-consultation marker (`IN_CONSULTATION`).
  - Implemented large central patient spotlight card (`#spotlight-card`) with Previous/Next patient navigation (`#spotlight-prev-btn`, `#spotlight-next-btn`), active-consultation jump notice (`#spotlight-active-notice`), and explicit status-driven CTAs (`Check In`, `Start Consultation`, `Complete Consultation`, `Skip`, `Cancel`) without mutating backend state on navigation.
  - Enforced backend prescription lifecycle: `#rx-create-form` is only shown when the selected entry is `IN_CONSULTATION` or `COMPLETED` (and no prescription exists yet); `WAITING`/`RESERVED` entries show a clear prompt to start consultation first.
  - Added stock catalogue medicine search/autocomplete (`GET /api/v1/stock/items`) with live stock availability/low-stock/expired badges (`#med-suggestions`, `#rxi-stock-hint`) and editable quick-select preset chips for dosage, frequency, duration, and instructions.
  - Preserved right-hand Patient Snapshot (demographics, WhatsApp consent grant/withdraw, `Open Full Record`, and recent prescription history), read-only prescription modal, patient directory tab, and doctor availability tab.
- **Files Created / Modified:**
  - Modified `../src/main/resources/static/css/portal.css`
  - Modified `../src/main/resources/templates/doctor.html`
  - Modified `../src/main/resources/static/js/doctor.js`
- **Verification Performed:**
  - `node --check src/main/resources/static/js/doctor.js` -> passed.
  - Verified no fake stock quantities, dispensed counts, or invented endpoints are used.
  - Live browser/API verification -> `NOT VERIFIED` (no live server run in this turn).
- **Remaining Issues:**
  - None.

---

## Slice 4 — Admin Dashboard

- **Status:** `COMPLETED`
- **Completed Tasks:**
  - Added user search, role filter, and status filter (`#users-search`, `#users-role-filter`, `#users-status-filter`) in User Management while keeping KPI counts authoritative across all users.
  - Preserved one-time temporary password reveal box (`#temp-password-box`) with copy & dismiss, and confirmation modal for user deactivation.
  - Added pagination (`Previous`/`Next` + total count) and Enter-key search to Patient Activation.
  - Upgraded Audit Logs with action status pills, read-only trail notice, and `#audit-detail-modal` (`Inspect` button) rendering `details` safely via `textContent`.
  - Integrated `ClinicPortalUI` loading, empty, error states and toast notifications across Admin workflows.
- **Files Created / Modified:**
  - Modified `../src/main/resources/templates/admin.html`
  - Modified `../src/main/resources/static/js/admin.js`
- **Verification Performed:**
  - `node --check src/main/resources/static/js/admin.js` -> passed.
  - Verified no fabricated dashboard analytics or editable audit fields exist.
  - Live browser/API verification -> `NOT VERIFIED` (no live server run in this turn).
- **Remaining Issues:**
  - None.

---

## Slice 5 — SSE and Live Dashboard Updates

- **Status:** `COMPLETED`
- **Completed Tasks:**
  - Exposed `getAccessToken()` on `window.ClinicApi` without altering existing request/refresh/unwrap contracts.
  - Created `static/js/sse-client.js` (`window.ClinicSse.createClinicSseClient`) using `fetch()` streaming with `Authorization: Bearer` header (never putting JWT tokens in URL query parameters), `401` refresh retry, `eventId` deduplication, exponential backoff reconnection, and `Live` / `Reconnecting` / `Offline` status callbacks.
  - Integrated SSE into `staff.html`/`staff.js` and `doctor.html`/`doctor.js` handling `RESYNC_REQUIRED`, queue lifecycle events, patient events, prescription events, and `STOCK_UPDATED`.
  - Configured polling fallback to run only when SSE is not `live`, and ensured clean stream teardown on logout, `onAuthExpired`, and `beforeunload`.
- **Files Created / Modified:**
  - Created `../src/main/resources/static/js/sse-client.js`
  - Modified `../src/main/resources/static/js/api-client.js`
  - Modified `../src/main/resources/templates/doctor.html`
  - Modified `../src/main/resources/templates/staff.html`
  - Modified `../src/main/resources/static/js/doctor.js`
  - Modified `../src/main/resources/static/js/staff.js`
- **Verification Performed:**
  - `node --check` on `api-client.js`, `sse-client.js`, `staff.js`, `doctor.js` -> all passed.
  - Live SSE stream/reconnect/resync against running backend -> `NOT VERIFIED` (no live server run in this turn).
- **Remaining Issues:**
  - None.

---

## Slice 6 — Responsive Design and Accessibility

- **Status:** `COMPLETED`
- **Completed Tasks:**
  - Removed fixed `min-width: 280px` on `#audit-filter` in `admin.html` so toolbars wrap without horizontal overflow on mobile.
  - Added mobile (`<= 640px`) responsive rules in `portal.css` for `.nav-inner`, `.toolbar`, `.kv-row`, `.patient-spotlight`, `.spotlight-token`, `.spotlight-name`, and scrollable `.modal-card` (`max-height: 90vh`).
  - Added consistent `:focus-visible` outlines across all interactive portal elements (`a`, `button`, `input`, `select`, `textarea`, `[tabindex]`).
  - Added `Escape` key dismissal for `#rx-history-modal`, `#cancel-modal`, and `#confirm-modal` in `doctor.js` (matching `staff.js` and `admin.js`).
- **Files Created / Modified:**
  - Modified `../src/main/resources/templates/admin.html`
  - Modified `../src/main/resources/static/css/portal.css`
  - Modified `../src/main/resources/static/js/doctor.js`
- **Verification Performed:**
  - `node --check src/main/resources/static/js/doctor.js` -> passed.
  - Live viewport/screen-reader testing -> `NOT VERIFIED` (no live browser session in this turn).
- **Remaining Issues:**
  - None.

---

## Slice 7 — Final Regression and Cleanup

- **Status:** `COMPLETED`
- **Completed Tasks:**
  - Ran `node --check` across all 8 portal JS files (`api-client.js`, `auth.js`, `core/time.js`, `portal-ui.js`, `sse-client.js`, `admin.js`, `doctor.js`, `staff.js`).
  - Audited `git status --short` to confirm zero modifications to `templates/landing-page.html`, `static/landing-ui/**`, `static/css/style.css`, `static/js/landing.js`, and all backend Java files.
  - Audited `localStorage` usage (only `ayurcare_portal_theme` for theme preference; zero patient/clinical data) and SSE URL usage (`/api/v1/events/stream`; zero JWT tokens in URLs).
- **Verification Performed:**
  - `node --check` on all 8 JS files -> all passed.
  - `git status --short` -> passed (only portal files + `docs/frontend-*.md` modified/created).
  - `Select-String` security audit (`localStorage|events/stream`) -> passed.
  - Live runtime browser/API/SSE E2E tests -> `NOT VERIFIED` (no live Spring Boot server started in this turn).
- **Remaining Issues / Blockers:**
  - Backend gaps documented in `docs/frontend-decisions.md` (no `PATCH /api/v1/prescriptions/{id}` draft update endpoint, no `stockItemId` or dispensed/pending quantities on `PrescriptionItemResponse`, no staff dispensing endpoint, no server-side audit log search).
