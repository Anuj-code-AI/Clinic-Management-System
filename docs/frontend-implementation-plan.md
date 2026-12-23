# Frontend Implementation Plan — Clinic Management System

**Status:** Planning specification  
**Scope:** Complete redesign of the ADMIN, DOCTOR and STAFF authenticated dashboards.  
**Out of scope:** The public landing page. Keep its current UI, layout, assets, animations, copy, styling and behaviour unchanged.

---

## 1. Product direction

The current dashboards are functional but too basic for a clinic that will be used throughout the day. The redesign should feel like a polished clinical operations product: information-dense where needed, calm, fast, readable and consistent.

The design should borrow the visual hierarchy of a streaming-service featured banner without turning the clinic dashboard into an entertainment UI:

- A horizontal, always-visible queue strip at the top.
- A large central patient/consultation “spotlight” card, similar in scale and composition to a movie-feature banner.
- Previous/next controls to move between patients.
- A clear selected-patient state and an explicit current-consultation state.
- Compact, high-speed actions for consultation, prescription and medicine allotment.
- Secondary information in tabs, drawers or side panels rather than crowding the main card.

The visual reference is **feature-banner composition**, not movie artwork, poster typography or entertainment branding. Clinical usability takes priority.

### Non-negotiable scope boundary

Do not modify:
- `landing-page.html`
- `static/landing-ui/**`
- `static/css/style.css` if it is used by the public landing page
- `static/js/landing.js`
- Public landing-page copy, images, navigation, animations, booking journey or responsive behaviour

If a shared file is genuinely used by both the landing page and portals, do not change it in a way that alters the landing page. Prefer portal-scoped styles and scripts.

---

## 2. Existing frontend baseline

The uploaded source contains:
- `templates/admin.html`
- `templates/doctor.html`
- `templates/staff.html`
- `templates/landing-page.html`
- `static/css/portal.css`
- `static/css/style.css`
- `static/js/admin.js`
- `static/js/doctor.js`
- `static/js/staff.js`
- `static/js/api-client.js`
- `static/js/auth.js`
- `static/js/core/time.js`
- `static/landing-ui/**`

The existing portal pages already have useful workflows. Preserve and improve them rather than throwing away working API integrations.

### Existing ADMIN page sections
- Internal user management and creation
- Patient account status/search
- Audit logs and pagination
- Confirmation modal
- Existing login/auth gate

### Existing DOCTOR page sections
- Queue and queue filters
- Consultation workspace
- Patient details and consent actions
- Prescription draft, items, finalization and voiding
- WhatsApp delivery and status
- Patient directory and patient record
- Prescription history
- Weekly availability

### Existing STAFF page sections
- Queue and queue filters
- Walk-in registration for existing/new patients
- Patient directory and registration
- Patient details and consent history
- Queue check-in/cancel operations

### Existing shared frontend infrastructure
- `api-client.js` provides authenticated API requests and refresh handling.
- `auth.js` manages portal authentication state.
- `core/time.js` centralizes clinic date/time formatting.
- `portal.css` is the portal styling base.

Do not replace these systems with a second independent API/auth/time implementation. Refactor only where necessary and preserve their existing contracts.

---

## 3. Design system for all portals

Create a cohesive design system scoped to authenticated portals.

### 3.1 Layout

- Desktop: fixed/collapsible left navigation, top header, scrollable main workspace.
- Tablet: collapsible navigation and responsive two-column content.
- Mobile: compact header, drawer navigation and stacked content; no horizontal page overflow.
- Keep the main content width readable. Avoid stretching forms and tables edge-to-edge on wide monitors.
- Use consistent spacing, card radius, border, elevation, typography and icon sizing.
- Use a restrained clinic-oriented palette. Do not use excessive gradients, glass effects or decorative animation.
- Use subtle transitions only for navigation, hover, selection and queue changes.

### 3.2 Dark/light mode

Add a visible theme toggle in the authenticated portal header.

Requirements:
- Both light and dark themes must be deliberately designed; dark mode must not simply invert colours.
- Use CSS custom properties/tokens for surfaces, text, borders, accent, success, warning, danger, focus and disabled states.
- Persist the user's choice in `localStorage`.
- On first visit, respect `prefers-color-scheme`.
- Avoid a flash of the wrong theme on initial render.
- Theme must apply consistently to tables, forms, modals, dropdowns, badges, queue cards, charts and empty/error states.
- Maintain accessible contrast and visible keyboard focus.
- Do not alter the public landing page theme.

Suggested implementation:
- Add portal-only theme tokens in `portal.css`.
- Add one small shared portal theme utility, or a carefully scoped block in existing shared portal JS.
- Do not duplicate separate theme logic in admin.js, doctor.js and staff.js.

### 3.3 Shared portal shell

All three dashboards should share:
- Clinic/product identity and portal role label
- Current user menu
- Theme toggle
- Logout
- Primary navigation
- Notification/connection indicator where relevant
- Page title and concise context
- Standard toast/alert and confirmation components
- Loading, empty, error and permission-denied states

Keep role-specific navigation and never show an action the role cannot perform.

---

## 4. DOCTOR dashboard — primary redesign

The doctor workspace is the most important part of this redesign. Optimize it for fast, repeated use during a full clinic day.

### 4.1 Proposed desktop composition

```text
┌──────────────────────────────────────────────────────────────────────────┐
│ Clinic | Doctor Workspace      Live ●     Theme     User      Logout     │
├──────────────────────────────────────────────────────────────────────────┤
│ TODAY'S QUEUE   [001 Asha] [002 Ravi] [003 Meera] [004 ...]  Search ...  │
│                 ← horizontal, scrollable, server-ordered queue →         │
├──────────────┬────────────────────────────────────────────┬──────────────┤
│ Navigation   │                                            │ Patient      │
│              │   LARGE PATIENT SPOTLIGHT / HERO CARD      │ Snapshot     │
│ Overview     │                                            │              │
│ Queue        │   TOKEN 002       WAITING / IN CONSULTATION│ Age / gender │
│ Patients     │   Ravi Sharma                              │ Consent      │
│ Availability │   Appointment / arrival details            │ Alerts       │
│              │                                            │ History      │
│              │   [Previous]   [Start / Resume] [Next]     │              │
│              │                                            │              │
│              ├────────────────────────────────────────────┤              │
│              │ Consultation | Prescription | History      │              │
│              │                                            │              │
│              │ Fast diagnosis / notes / follow-up         │              │
│              │ Medicine search + compact medicine cards   │              │
│              │                                            │              │
│              │ [Save Draft] [Finalize] [Print / Deliver]  │              │
└──────────────┴────────────────────────────────────────────┴──────────────┘
```

The exact dimensions can vary with viewport. The queue and selected-patient card must remain the visual priority.

### 4.2 Horizontal queue strip

At the top of the doctor workspace:
- Display queue token number and patient display name.
- Show concise status: WAITING, IN_CONSULTATION, COMPLETED, SKIPPED, CANCELLED, EXPIRED.
- Distinguish active waiting entries from reserved/not-checked-in entries.
- Visually highlight the currently selected patient.
- Show a small marker for the active consultation.
- Allow horizontal scroll, mouse wheel/trackpad and keyboard navigation.
- Selecting a queue item selects that patient in the central spotlight.
- Previous/next controls navigate the currently loaded, server-ordered queue.
- Do not treat carousel order as queue priority. Navigating to a patient must not change their queue number or status.
- Do not automatically start a consultation merely because a patient is selected.
- Completed/skipped/cancelled entries may be shown in a filter/history view, not mixed into the active waiting line without a clear distinction.
- Use server queue date and queue number as the ordering authority.

### 4.3 Large patient spotlight card

The central card should have a feature-banner composition:
- Large patient name and token number.
- Status chip and appointment/arrival context.
- High-contrast, readable information hierarchy.
- Compact patient facts only when available and permitted.
- Main actions: select/continue consultation, start consultation (when valid), open patient record, view history.
- Previous and next patient controls.
- A clear indication when the selected patient is not the currently active consultation.

Do not use patient photos as decorative hero imagery. Do not invent patient data. Use abstract clinic branding, neutral surfaces and typography instead.

### 4.4 Selection versus consultation lifecycle

The user wants to move between patients and prescribe at a convenient time. Support navigation without breaking the existing consultation state machine.

Rules:
- Selecting a patient is a UI selection only; it must not mutate backend queue state.
- Only call the existing start-consultation API when the doctor explicitly starts that consultation.
- Prescription creation must respect the backend rule that it is allowed only for an IN_CONSULTATION or COMPLETED queue entry.
- If the selected patient is still WAITING, show the permitted action to start consultation; do not silently create a prescription.
- If a patient has an existing draft, load it rather than creating duplicates.
- Finalized/void prescriptions are read-only according to backend rules.
- If doctor wants to inspect a different patient while one consultation is active, allow viewing only if the current workflow permits it; clearly show which consultation is active. Do not silently change active queue state.
- Do not allow multiple active consultations unless the backend explicitly supports them.

### 4.5 Consultation workspace

Use a small number of clearly separated fields:
- Diagnosis
- Notes
- Follow-up recommendation/date

Avoid a huge form. Use progressive disclosure for optional details and sensible text areas. Keep save-draft and finalize actions visually distinct.

### 4.6 Prescription and medicine allotment — reduce overhead

The prescription workflow must be fast. Do not require the doctor to repeatedly type medicine details that can be selected or prefilled.

Preferred interaction:
1. Search medicine by name.
2. Show compact result cards with medicine name, unit and stock availability where the existing API permits.
3. Select a medicine.
4. Show a compact inline editor or side drawer with dosage, frequency, duration and quantity.
5. Use quick-select chips/presets for common values only where the doctor can still enter a custom value.
6. Add the medicine with one clear action.
7. Show the added item in a compact prescription list.
8. Keep the doctor in the same workspace.

Suggested compact medicine card:

```text
┌─────────────────────────────────────────────────────────────┐
│ Ashwagandha Churna                         In stock: 24     │
│ [Dosage ▼] [Frequency ▼] [Duration ▼] [Quantity]            │
│                                      [Add to prescription]   │
└─────────────────────────────────────────────────────────────┘
```

The values above are illustrative only. Do not invent catalogue entries, stock quantities, doses or medical recommendations.

Important backend constraints:
- Use the existing stock catalogue and prescription item APIs.
- Do not implement medicine allotment as a frontend-only stock decrement.
- The current stock API exposes catalogue, low-stock and stock-movement operations. Prescription item creation/removal is handled by prescription APIs. Inspect the actual service implementation to determine whether adding a prescription item automatically dispenses stock and how prescribed/dispensed/pending quantities are represented.
- Display prescribed, dispensed and pending quantities only if the actual API response exposes them.
- Do not allow the frontend to calculate or persist stock balance independently.
- If stock is insufficient, clearly show the backend's returned result and pending quantity where available.
- Do not permit deleting a dispensed prescription item if the backend requires a reversal workflow.
- Finalize only after explicit confirmation; finalized prescriptions must be read-only.
- WhatsApp delivery must remain doctor-initiated and consent-gated. Show delivery status from the existing delivery-status API; do not display “sent” merely because a request was queued.

### 4.7 Patient history

Provide a compact history panel:
- Previous prescriptions, newest first.
- Date, status and concise summary.
- Open a historical prescription in read-only mode.
- Consent status/history.
- Avoid showing full historical content in the queue strip.
- Use the existing patient-level prescription history endpoint, which is doctor-only.

### 4.8 Doctor dashboard responsive behaviour

- Desktop: queue strip + hero card + right patient snapshot/sidebar.
- Tablet: hero card and patient snapshot stacked or collapsible.
- Mobile: queue strip horizontally scrollable; hero card full width; secondary panels in tabs/drawers.
- Prescription controls must remain usable without horizontal scrolling.

---

## 5. STAFF dashboard redesign

Staff should have a front-desk operations workspace, not a copy of the doctor page.

### 5.1 Main layout

- Top summary row: reserved, waiting, in consultation, last token.
- Large active queue panel as the primary area.
- Fast “Register Walk-in” action.
- Patient search and registration in a side panel or modal.
- Queue status and appointment source filters.
- Clear distinction between reserved appointments and checked-in waiting patients.

### 5.2 Queue operations

Use the same visual queue language as doctor:
- Token number, patient name, source, appointment/arrival details and status.
- Server ordering by queue date and queue number.
- Clear check-in, skip and cancel actions according to current permissions.
- Confirm cancellation and require the existing reason field.
- Prevent duplicate walk-in submission while a request is in progress.
- Show the created token clearly after successful registration.
- SSE updates refresh the relevant queue state without a full page reload.

### 5.3 Patient workflow

- Search before creating a patient.
- Reuse an existing patient when found; do not create duplicates just to register a walk-in.
- New patient form should be compact and grouped into essential and optional fields.
- Keep consent recording visible and understandable.
- Do not expose doctor-only prescription history or actions to staff unless backend authorization explicitly allows them.
- Patient details and consent history should be accessible without losing the current queue context.

### 5.4 Staff dispensing / medicine handoff

If the backend supports a staff dispensing workflow:
- Show prescription/dispensing status and pending medicines.
- Make medicine handoff a concise checklist with clear item name, quantity and status.
- Confirm completion only through the actual backend API.
- Do not add a “dispensed” button if no authorized backend operation exists.
- Do not show clinical diagnosis/notes to staff unless the current backend policy explicitly allows it.

---

## 6. ADMIN dashboard redesign

Admin needs a professional control centre focused on access, system oversight and auditability.

### 6.1 Overview

- User totals and active/inactive counts.
- Doctor and staff account counts.
- Recent administrative/security activity, using the existing audit endpoint.
- Clear warnings for inactive accounts or relevant security events if the data supports them.
- No fabricated analytics or chart values.

### 6.2 User management

- Modern table with search/filter where supported.
- Role, username, email, status and created information only where the API returns it.
- Create user in a compact modal/drawer.
- Role selection restricted to existing ADMIN/DOCTOR/STAFF rules.
- Display temporary credentials once only, with explicit warning and copy action.
- Active/inactive toggle with confirmation.
- Do not expose passwords after creation or invent a password reset API.

### 6.3 Patient account status

- Search and filter using existing patient API query parameters.
- Display patient account status and safe summary fields.
- Activate/deactivate only through existing permitted APIs.
- Do not let admin UI bypass backend role restrictions.

### 6.4 Audit logs

- Make audit logs a first-class admin screen.
- Search/filter only if supported by backend; otherwise use existing pagination.
- Show actor, action, entity type/ID, timestamp, IP and details as returned.
- Use readable action badges and a detail drawer for long details.
- Do not render audit `details` as trusted HTML.
- Never expose tokens, OTPs, passwords or unnecessary clinical payloads.
- Make clear that audit records are historical and should not be editable from the UI.

---

## 7. SSE and live dashboard integration

The current source contains an SSE endpoint at:

`GET /api/v1/events/stream`

The portal redesign must integrate with the actual backend event names from the current source, not invent a second event protocol.

### Client behaviour

- Establish one SSE connection per authenticated portal tab/session.
- Do not create a new connection every time a tab/panel is opened.
- Show `Live`, `Reconnecting` and `Offline` states.
- On `RESYNC_REQUIRED`, fetch the authoritative current queue and relevant dashboard data.
- On patient events, refresh the affected patient search/record where appropriate.
- On walk-in/check-in/skip/cancel/expiry/consultation events, refresh the queue and counters.
- On prescription events, refresh the selected patient's prescription state/history where appropriate.
- On stock updates, refresh stock/medicine availability where the screen uses it.
- Deduplicate using event ID where possible.
- Do not append queue entries blindly; reconcile with the backend's server-ordered queue.
- Fall back to a slower polling interval while SSE is unavailable.
- Stop polling when SSE is healthy if the data can be kept current through events, but retain a low-frequency reconciliation safety net if needed.
- Close the stream on logout and clean up event listeners.
- Do not put JWT access tokens in the SSE URL.

### Authentication compatibility

Native browser `EventSource` cannot set arbitrary Authorization headers. Inspect `api-client.js` and the actual auth model before implementation:
- If the stream is authenticated by an appropriately scoped HttpOnly cookie, configure `withCredentials` and CORS deliberately.
- If the current access token is held in JavaScript and sent only in the Authorization header, use a streaming `fetch()` client or a vetted compatible implementation.
- Never put access or refresh tokens in query parameters.
- Do not weaken Spring Security to make SSE work.

---

## 8. API contract — use existing APIs only

Build a route-to-UI matrix from the current controllers before implementing the redesign.

Known current API surface from the uploaded source includes:

| UI feature | Existing API |
|---|---|
| Patient search/list | `GET /api/v1/patients` |
| Patient create | `POST /api/v1/patients` |
| Patient details | `GET /api/v1/patients/{patientId}` |
| Patient update | `PATCH /api/v1/patients/{patientId}` |
| Patient activate/deactivate | `PATCH /api/v1/patients/{patientId}/activate`, `/deactivate` |
| Queue | `GET /api/v1/queue` |
| Queue start/complete | `PATCH /api/v1/queue/{id}/start`, `/complete` |
| Queue skip/cancel/check-in | `PATCH /api/v1/queue/{id}/skip`, `/cancel`, `/check-in` |
| Walk-in registration | `POST /api/v1/walk-ins` |
| Prescription create | `POST /api/v1/prescriptions` |
| Prescription by ID / queue entry | `GET /api/v1/prescriptions/{id}`, `GET /api/v1/prescriptions/queue-entry/{queueEntryId}` |
| Prescription item add/remove | `POST /api/v1/prescriptions/{id}/items`, `DELETE /api/v1/prescriptions/{id}/items/{itemId}` |
| Prescription finalize/void | `PATCH /api/v1/prescriptions/{id}/finalize`, `/void` |
| Prescription WhatsApp request/status | `POST /api/v1/prescriptions/{id}/send-whatsapp`, `GET /api/v1/prescriptions/{id}/delivery-status` |
| Patient prescription history | `GET /api/v1/patients/{patientId}/prescriptions` (doctor-only) |
| Consent record/history/current | `POST/GET /api/v1/patients/{patientId}/consents` and `/current` |
| Stock catalogue/low stock | `GET /api/v1/stock/items`, `GET /api/v1/stock/items/low` |
| Stock create/movement/history | `POST /api/v1/stock/items`, `POST /api/v1/stock/items/{id}/movements`, `GET /api/v1/stock/items/{id}/movements` |
| Doctor availability | `/api/v1/doctor-availability` |
| Admin users | `/api/v1/admin/users` |
| Admin audit logs | `GET /api/v1/admin/audit-logs` |
| SSE | `GET /api/v1/events/stream` |

This is a starting inventory, not a substitute for reading every controller and matching exact DTO schemas and authorization. Preserve `ApiResponse<T>` unwrapping and existing pagination contracts from `api-client.js`.

If a desired UI action has no backend endpoint, mark it as a backend gap. Do not fake it, overload an unrelated endpoint or weaken authorization.

---

## 9. Implementation slices

Implement in this order. Do not attempt a complete rewrite in one pass.

### Slice 1 — Audit and design foundation
- Inspect current HTML, CSS and JS for all three portals.
- Map every existing UI action to its API.
- Record existing working behaviour before changing markup.
- Define portal design tokens and shared shell.
- Confirm public landing page files remain untouched.

**Acceptance:** UI/API inventory and design specification approved; no behaviour changed.

### Slice 2 — Shared portal shell and theme
- Implement navigation/header shell.
- Implement dark/light mode.
- Add shared loading, empty, error, toast and confirmation patterns.
- Ensure current auth/login/logout flows still work.

**Acceptance:** All three portals share a consistent shell and theme; landing page is visually and functionally unchanged.

### Slice 3 — Staff dashboard
- Redesign queue-first front desk workspace.
- Improve walk-in and patient registration.
- Integrate SSE and safe REST reconciliation.
- Preserve existing permissions and workflows.

**Acceptance:** Staff can perform all existing tasks without regressions; queue updates live.

### Slice 4 — Doctor dashboard
- Implement horizontal queue strip.
- Implement central patient spotlight card and previous/next navigation.
- Implement compact consultation workspace.
- Simplify medicine search/add and prescription item editing.
- Integrate patient prescription history, consent and WhatsApp delivery status.
- Integrate SSE.

**Acceptance:** Doctor can select and navigate patients, explicitly start consultations, create/edit drafts where allowed, add medicines efficiently, finalize correctly and view history without excessive navigation or typing.

### Slice 5 — Admin dashboard
- Redesign overview, user management, patient status and audit logs.
- Improve tables, filters, detail drawers and confirmation flows.
- Preserve one-time temporary credential display.

**Acceptance:** Every existing admin capability remains available, secure and auditable.

### Slice 6 — Responsive/accessibility and visual polish
- Desktop/tablet/mobile validation.
- Keyboard navigation and focus management.
- Contrast, reduced motion, readable status colours.
- Form validation and modal accessibility.
- No horizontal overflow.

**Acceptance:** All critical flows work at supported viewport sizes and with keyboard navigation.

### Slice 7 — Full frontend regression
- Verify every current API integration.
- Verify auth refresh/expiry and logout.
- Verify SSE reconnect and fallback.
- Verify loading/error/empty states.
- Verify dark/light theme persistence.
- Verify no public landing page regressions.

**Acceptance:** Regression matrix completed with actual test evidence.

---

## 10. Quality and interaction requirements

- No fake dashboard metrics, sample patients or fabricated stock.
- No buttons without working actions.
- No browser alerts for normal workflows; use consistent in-app toasts/modals.
- Prevent duplicate form submissions.
- Disable actions while requests are in flight.
- Preserve server validation messages in a user-friendly form.
- Confirm irreversible operations.
- Never put patient-sensitive data in URLs, local storage or analytics.
- Do not store clinical notes or prescription contents in local storage.
- Escape user-generated content before rendering.
- Keep access tokens out of URLs and logs.
- Use semantic HTML and accessible labels.
- Provide skeleton/loading states without flashing empty tables.
- Keep date/time handling in `core/time.js`; do not introduce independent timezone logic.
- Preserve existing backend response wrappers and API client error handling.
- Avoid adding large UI dependencies without justification; prefer the existing stack and assets.

---

## 11. Required deliverables and progress tracking

Create or update:
- `docs/frontend.md` — this specification.
- `docs/frontend-api-matrix.md` — exact endpoint/DTO/role mapping for each UI action.
- `docs/frontend-progress.md` — slice-by-slice progress and regression status.
- Optional design screenshots/mockups may be added under `docs/ui-reference/` if created.

For each slice, record:
- Status: NOT STARTED / IN PROGRESS / BLOCKED / DONE
- Files changed
- Existing behaviour preserved
- APIs used
- API gaps discovered
- Tests performed and exact results
- Accessibility/responsive checks
- Landing-page regression check

Do not mark a slice DONE just because markup was written.

---

## 12. Instructions to the implementation agent

1. Read the current source and this plan before editing.
2. Keep the public landing page completely unchanged.
3. Do not replace the backend API client or authentication flow.
4. Do not invent APIs or payload fields.
5. Do not remove any existing portal feature without documenting an approved replacement.
6. Work one slice at a time and update `docs/frontend-progress.md`.
7. Start with Slice 1 audit. Then implement Slice 2 and proceed in order.
8. Do not run tests/build unless authorized by the project owner; if not run, label them NOT RUN.
9. Do not claim success without evidence.
10. Keep the doctor queue/spotlight experience as the primary design priority.
