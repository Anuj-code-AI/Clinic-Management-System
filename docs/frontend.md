# Frontend Implementation & API Integration Guide

## 1. Objective

Build the first usable frontend for the existing clinic backend. Implement exactly these four user-facing areas:

1. Public landing page with online appointment booking.
2. Doctor portal.
3. Staff portal.
4. Admin portal.

Doctor and Staff portals must begin with a login interface. Admin portal must also be protected by login. The login API returns an access token and sets a refresh-token cookie.

**Do not build a new backend. Do not invent endpoints.** Integrate the APIs documented in `openapi.json` and verify any ambiguity against the controller source.

## 2. Read-this-first instructions for the AI

Do not scan the entire repository. Work slice-wise.

1. Inspect `src/main/resources/templates/landing-page.html`, `src/main/resources/static/css/style.css`, and `src/main/resources/static/js/script.js` first.
2. Inspect only the controller/DTO source files corresponding to the current UI slice when necessary.
3. Reuse and improve the existing landing page and its assets. Do not replace it with a generic template.
4. Add new templates and JS/CSS files for Doctor, Staff and Admin portals if that is cleaner.
5. Do not read the entire Java project or all resources at once.
6. Do not change backend API contracts to make frontend integration easier.
7. Do not add mock/demo API responses to production UI. If backend returns an error, show it.
8. Keep API calls in a small shared client module; do not duplicate fetch/auth logic across pages.
9. Build one page/feature slice at a time and keep the application runnable.
10. Do not claim a feature works until it has been integrated against the actual API response shape.

## 3. Existing frontend files and routing

Existing files in the supplied source archive:

- `src/main/resources/templates/landing-page.html`
- `src/main/resources/static/css/style.css`
- `src/main/resources/static/js/script.js`
- `PageController` maps `/`, `/index`, `/landing-page` to the landing page.

Reuse these files. Add separate files where needed, for example:

```text
src/main/resources/templates/
  landing-page.html
  doctor.html
  staff.html
  admin.html

src/main/resources/static/
  css/
    style.css
    portal.css
  js/
    api-client.js
    landing.js
    doctor.js
    staff.js
    admin.js
```

Adapt filenames and paths to the existing project conventions. If using Thymeleaf, templates should be returned by MVC controller view names. Do not redirect to `/templates/landing-page.html` as a raw resource path unless the project is explicitly configured for that. Confirm the actual view resolver behaviour before changing PageController.

Suggested routes (add PageController mappings as needed):
- `/` or `/landing-page` → public landing page.
- `/doctor` → doctor login, then doctor dashboard after authentication.
- `/staff` → staff login, then staff dashboard after authentication.
- `/admin` → admin login, then admin dashboard after authentication.

The login form may be a gate on the same page; do not create a separate fifth page unless necessary.

## 4. Shared API client and authentication

Create one shared API helper, e.g. `static/js/api-client.js`.

### Base URL
Use relative same-origin API paths (`/api/v1/...`) unless deployment requires a configured API base URL.

### Login
`POST /api/v1/auth/login`

Request:
```json
{ "username": "string", "password": "string" }
```

Success data:
```json
{
  "accessToken": "JWT",
  "expiresAt": "ISO-8601 timestamp",
  "username": "string",
  "role": "ADMIN | DOCTOR | STAFF"
}
```

The response is wrapped in `ApiResponse`:
```json
{
  "success": true,
  "message": "Login successful",
  "data": { "...": "AuthResponse" },
  "timestamp": "..."
}
```

The backend also sets `refreshToken` as an HttpOnly cookie. JavaScript must not attempt to read this cookie.

### Token handling
- Keep the access token in memory for the active tab/session; avoid localStorage/sessionStorage for long-lived JWT persistence.
- Send `Authorization: Bearer <accessToken>` on protected API requests.
- Send `credentials: "include"` on login, refresh and logout calls so the HttpOnly refresh cookie is accepted.
- On page reload, call `POST /api/v1/auth/refresh` with credentials included; if successful, keep the returned access token in memory. If it fails, show login.
- `POST /api/v1/auth/logout` with credentials included; clear in-memory token and return to login.
- `GET /api/v1/auth/me` confirms the current user and role.
- On 401 from a protected request, attempt one refresh, retry the original request once, then return to login if refresh fails. Prevent multiple simultaneous refresh storms.
- On 403, show an access-denied message; do not silently retry.
- Never put passwords or temporary passwords in browser storage or console logs.
- After login, check `data.role`. A DOCTOR must not enter Staff/Admin UI; STAFF must not enter Doctor/Admin UI; ADMIN must not enter Doctor/Staff UI unless the product owner explicitly approves cross-role access.

### CORS and CSRF notes
The current backend disables CSRF and uses stateless security. Do not assume this is safe for cookie refresh endpoints in every deployment. The frontend should use same-origin hosting where possible. Do not work around server security errors by weakening browser security. Report required backend CORS/CSRF changes separately.

## 5. Page 1 — Public landing page and online booking

### Reuse
Start from existing `landing-page.html`, `style.css`, and `script.js`. Preserve the clinic branding, layout and responsive behaviour while replacing any demo/simulated interactions with real API calls.

### Booking flow
1. User fills patient details:
   - `fullName` (required)
   - `phone` in E.164 format, e.g. `+919876543210` (required)
   - `email` (optional)
   - `dateOfBirth` (optional)
   - `gender` (optional; inspect enum values in source)
   - `address` (optional)
   - appointment date and start time.
2. Load available slots:
   - `GET /api/v1/booking/availability?date=YYYY-MM-DD`
   - Response is `ApiResponse<AvailableSlotsResponse>`.
   - `data.slots` contains `{startTime,endTime}`.
   - Display `data.timezone` and `data.slotDurationMinutes`.
   - Disable past dates and dates outside the backend booking horizon; backend remains authoritative.
3. Send OTP:
   - `POST /api/v1/booking/otp/send`
   - Body: `{ "phone": "+919876543210" }`
   - Save returned `data.challengeId` in memory.
   - Show expiry/resend countdown from `data.expiresAt` and `data.resendAfterSeconds`.
4. Verify OTP:
   - `POST /api/v1/booking/otp/verify`
   - Body: `{ "challengeId":"UUID", "phone":"+...", "otp":"8 digits" }`
   - IMPORTANT: backend `VerifyOtpRequest` requires exactly **8 digits**. The existing HTML currently appears to present six OTP boxes/copy. Update it to eight digits. Do not alter backend validation to fit old UI.
   - Verification returns `ApiResponse<Void>`.
5. Create booking:
   - `POST /api/v1/booking`
   - Body includes patient fields, `appointmentDate`, selected `startTime`, and `otpChallengeId` (same challenge ID returned by OTP send).
   - Do not send the OTP itself in the booking request.
   - Backend response is HTTP 201 `ApiResponse<BookingResponse>`.
   - Show `bookingReference`, date/time, queue number and appointment status from `data`.
6. Handle failures:
   - Show validation errors from `errors` when available.
   - On slot conflict/409, reload availability and ask user to choose another slot.
   - Never show a fake booking confirmation or simulated WhatsApp notification.
   - Do not claim that appointment confirmation/pass was sent through WhatsApp unless an actual backend endpoint exists and returns that outcome. The current public booking response does not promise this.

### Booking UI states
- Initial details/slot selection.
- OTP requested.
- OTP verification.
- Booking submission.
- Booking success.
- Recoverable failure (expired OTP, slot taken, rate limited, network error).

## 6. Page 2 — Doctor portal

### Login gate
- Show username/password form first.
- Call login API and require `role === "DOCTOR"`.
- After login/refresh, call `/api/v1/auth/me`.
- Show doctor dashboard only after role confirmation.

### Main dashboard sections

#### A. Today's queue
`GET /api/v1/queue?date=YYYY-MM-DD&page=0&size=50&sort=queueNumber,asc`

- Render queue number, patient name, phone, source, status, appointment link if present.
- Allow filtering by status/source/search.
- Refresh/poll periodically (e.g. 10–20 seconds) and provide manual refresh.
- Do not assume a live websocket exists; this is ordinary REST polling.

#### B. Patient details
- Search: `GET /api/v1/patients?search=...&page=0&size=20`
- Detail: `GET /api/v1/patients/{patientId}`
- Update if required: `PATCH /api/v1/patients/{patientId}`
- Consent history/current state:
  - `GET /api/v1/patients/{patientId}/consents`
  - `GET /api/v1/patients/{patientId}/consents/current`
- Record consent when the patient has actually agreed:
  - `POST /api/v1/patients/{patientId}/consents`
  - Body: `{ "consentType":"WHATSAPP_PRESCRIPTION_DELIVERY", "granted":true }`
  - This creates a consent record. It is not a checkbox-only frontend state. Wait for API success before treating consent as recorded.
  - To record withdrawal, send `granted:false` with the same consent type.
- Do not assume patient phone is unique; several patients may share a number.

#### C. Consultation queue actions
- Start: `PATCH /api/v1/queue/{id}/start`
- Complete: `PATCH /api/v1/queue/{id}/complete`
- Skip: `PATCH /api/v1/queue/{id}/skip`
- Cancel: `PATCH /api/v1/queue/{id}/cancel` with `{ "reason":"..." }`
- Check-in: `PATCH /api/v1/queue/{id}/check-in`
- Respect the current status and disable actions that are not applicable. Backend is authoritative.
- Do not create a separate consultation notes endpoint; none is present in this source snapshot.

#### D. Prescription workflow
- Create draft: `POST /api/v1/prescriptions`
  ```json
  { "queueEntryId":"UUID", "diagnosis":"...", "notes":"...", "followUpDate":"YYYY-MM-DD" }
  ```
- Get by ID: `GET /api/v1/prescriptions/{id}`
- Get by queue entry: `GET /api/v1/prescriptions/queue-entry/{queueEntryId}`
- Add item: `POST /api/v1/prescriptions/{id}/items`
  ```json
  {
    "medicineName":"Medicine",
    "dosage":"1 tablet",
    "frequency":"Twice daily",
    "durationDays":5,
    "quantity":10,
    "instructions":"After food",
    "sortOrder":0
  }
  ```
- Remove item: `DELETE /api/v1/prescriptions/{id}/items/{itemId}`
- Finalize: `PATCH /api/v1/prescriptions/{id}/finalize`
- Void: `PATCH /api/v1/prescriptions/{id}/void`
- Only show send action for a finalized prescription with current consent granted.
- Send WhatsApp: `POST /api/v1/prescriptions/{id}/send-whatsapp`
- Delivery status: `GET /api/v1/prescriptions/{id}/delivery-status`
- The backend currently checks the latest consent record before queuing delivery. Do not bypass that check or show “sent” merely because the request was accepted. Show queued/submitted/delivered/failed according to delivery status.
- Prescription finalization is separate from dispensing. No stock management UI is in scope.

#### E. Doctor availability (if exposed to doctor)
- List: `GET /api/v1/doctor-availability`
- Create: `POST /api/v1/doctor-availability`
- Read one: `GET /api/v1/doctor-availability/{id}`
- Update: `PUT /api/v1/doctor-availability/{id}`
- Toggle active: `PATCH /api/v1/doctor-availability/{id}/active` body `{ "active":true }`
- Delete: `DELETE /api/v1/doctor-availability/{id}`
- Request create/update body: `{ "dayOfWeek":"MONDAY", "startTime":"09:00:00", "endTime":"17:00:00" }`
- Confirm exact role/business rules from backend before presenting controls.

## 7. Page 3 — Staff portal

### Login gate
- Same login/refresh/logout mechanism.
- Require `role === "STAFF"`.

### Staff dashboard sections

#### A. Today's queue
- `GET /api/v1/queue?date=YYYY-MM-DD&page=0&size=50&sort=queueNumber,asc`
- Poll periodically and allow manual refresh.
- Show queue number, patient, phone, source, status and check-in state.

#### B. Patient search and registration
- Search patients: `GET /api/v1/patients?search=...&page=0&size=20`
- Patient detail: `GET /api/v1/patients/{patientId}`
- Create patient: `POST /api/v1/patients`
- Update patient: `PATCH /api/v1/patients/{patientId}`
- Staff can create/update patients according to current role annotations. Do not expose activate/deactivate controls to Staff.

#### C. Walk-in registration
- `POST /api/v1/walk-ins`
- Request can contain an existing `patientId`, or new patient details (`fullName`, `phone`, optional email/dateOfBirth/gender/address).
- Existing patient and new-patient flows should be distinct in UI.
- Response is a direct `WalkInResponse`, not wrapped in `ApiResponse`.
- Show queue number and status returned by server.

#### D. Queue operations
Staff may:
- Check in: `PATCH /api/v1/queue/{id}/check-in`
- Skip: `PATCH /api/v1/queue/{id}/skip`
- Cancel: `PATCH /api/v1/queue/{id}/cancel` with reason.
Staff may not start or complete a consultation; those endpoints are DOCTOR-only.

#### E. Consent recording (when staff actually obtains patient agreement)
- Current consent: `GET /api/v1/patients/{patientId}/consents/current`
- History: `GET /api/v1/patients/{patientId}/consents`
- Record: `POST /api/v1/patients/{patientId}/consents`
- Request: `{ "consentType":"WHATSAPP_PRESCRIPTION_DELIVERY", "granted":true|false }`
- Only record what the patient actually agreed to. Do not silently tick consent by default.

#### F. Availability (optional operational section)
Staff has access to the doctor availability controller in the current code. Only expose this if the clinic wants staff to manage schedules.

## 8. Page 4 — Admin portal

### Login gate
- Use same login endpoint.
- Require `role === "ADMIN"`.
- Do not expose public registration.

### A. User management
- List: `GET /api/v1/admin/users`
- Create: `POST /api/v1/admin/users`
  ```json
  { "username":"doctor1", "email":"doctor@example.com", "role":"DOCTOR" }
  ```
- Response includes `temporaryPassword`, shown only once.
  - Display it once in a secure reveal/copy panel.
  - Warn admin to deliver it securely.
  - Do not store it in localStorage, sessionStorage, analytics or console logs.
- Activate/deactivate: `PATCH /api/v1/admin/users/{id}/active?value=true|false`
- There is no delete-user endpoint in this source. Implement deactivation, not destructive deletion. Label it “Deactivate user”, not “Delete”.

### B. Audit log viewer
- `GET /api/v1/admin/audit-logs?page=0&size=50&sort=createdAt,desc`
- Display actor, action, entity type/id, IP and timestamp where returned.
- Treat audit data as sensitive. Do not expose admin logs to other roles.
- The current endpoint is paginated REST. There is no SSE/WebSocket endpoint for true push/live logs. Simulate near-live updates by polling every 5–10 seconds while the Admin audit tab is open, with pause/resume and manual refresh.
- Avoid polling when tab is hidden or admin logs out.
- Do not promise true streaming.

## 9. API response handling

Most endpoints return this envelope:

```json
{
  "success": true,
  "message": "Human-readable message",
  "data": {},
  "timestamp": "2026-12-15T10:00:00Z"
}
```

Read payloads from `response.data.data`, not `response.data` itself.

Exceptions in this source snapshot:
- `POST /api/v1/walk-ins` returns `WalkInResponse` directly.
- Doctor availability endpoints return direct DTO/list responses.
- `GET /api/v1/queue-counters/{queueDate}` returns direct DTO.
- Public PDF returns PDF bytes.
- Twilio webhook is server-to-server only.

Handle non-2xx responses. The exact error envelope comes from `GlobalExceptionHandler`; inspect that class if the UI needs detailed field-level error rendering. Do not assume every error is JSON.

## 10. Navigation and page permissions

| Page | Role | Main capabilities |
|---|---|---|
| Landing | Public | Availability, OTP, online booking |
| Doctor | DOCTOR | Queue, patient records, consultation lifecycle, prescription, WhatsApp delivery |
| Staff | STAFF | Patient search/create, walk-ins, check-in, queue support, consent recording |
| Admin | ADMIN | Internal user management, audit logs |

Do not display actions merely because a route exists. Follow the role annotations in the backend.

## 11. UI/UX requirements

- Responsive desktop/tablet/mobile layout.
- Clear loading, empty, success and error states.
- Disable submit buttons during requests to prevent duplicate bookings/actions.
- Confirm destructive or irreversible actions (void prescription, cancel queue entry, deactivate user).
- Display timestamps in clinic timezone (`Asia/Kolkata`) while preserving API ISO timestamps.
- Format phone numbers consistently; submit E.164 to public OTP/booking endpoints.
- Use accessible labels, keyboard navigation and visible focus.
- Use server-provided statuses rather than hard-coded assumptions.
- Avoid fake live data, fake WhatsApp notifications and fake success banners.
- Keep clinical details out of browser console logs and analytics.

## 12. Explicitly out of scope for this frontend pass

- Inventory, medicine stock, batches and dispensing.
- Patient self-service login/dashboard; current public flow is booking, not a patient-auth account.
- True live audit-log streaming; current admin endpoint supports polling.
- Appointment cancellation/rescheduling APIs (not present in this source snapshot).
- WhatsApp appointment reminders/booking.
- Any API not listed in `openapi.json`.

## 13. Suggested implementation order

Implement in small slices, keeping the app runnable after each:

1. Shared API client + login/refresh/logout + role guards.
2. Landing page availability and booking form.
3. Landing page OTP send/verify and booking submission.
4. Staff queue + walk-in registration.
5. Staff patient search/details/update + consent history/recording.
6. Doctor queue + queue actions.
7. Doctor patient detail + prescription draft/items/finalize.
8. Doctor consent + WhatsApp send + delivery status.
9. Admin user list/create/deactivate.
10. Admin audit log polling and filters.
11. Responsive polish, error handling and end-to-end manual verification.

At the end of each slice, report:
- Files inspected.
- Files created/modified.
- APIs integrated.
- Roles/permissions checked.
- Manual verification performed or NOT RUN.
- Remaining gaps.

## 14. Important source-derived mismatches / cautions

1. The existing landing HTML appears to present a six-digit OTP, but backend `VerifyOtpRequest` requires eight digits. Update the frontend to eight digits.
2. `AdminUserController` has no delete endpoint. Deactivate users using the active toggle.
3. `AdminAuditController` provides paginated polling, not streaming.
4. The existing booking response does not establish that an appointment pass or confirmation WhatsApp message is sent. Do not invent this UX.
5. `PrescriptionController` is class-level DOCTOR-only. Staff must not see prescription authoring/sending controls.
6. `PrescriptionController` checks consent in backend before send; frontend should show current consent and record it through the existing consent API when appropriate.
7. `WalkInController`, availability endpoints and queue-counter endpoint return direct DTOs rather than the common `ApiResponse` envelope.
8. The public PDF URL is for Twilio's media fetch. Do not expose or construct it as a normal patient-facing page.
