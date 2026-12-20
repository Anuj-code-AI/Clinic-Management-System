# Antigravity Task: API Contract Audit + Complete Clinic Portals

## Objective

Work on the existing clinic management application. Complete two connected tasks:

1. Verify and correct `docs/openapi.json` so it accurately documents every real API endpoint, request DTO, response DTO, status code, security requirement, query/path parameter, and relevant schema.
2. Audit and improve the doctor, staff, and admin frontends. Implement missing frontend functionality for existing APIs, identify backend API capabilities that are genuinely missing, and build a practical, polished clinical workspace using the existing landing-page visual identity.

This is an implementation task. Do not stop after producing an audit report or mockups. Make the changes, update documentation, and report what was actually completed.

---

# Part A — Ground rules and source of truth

## A1. Inspect the supplied project, not a hypothetical architecture

Use the current source tree and `docs/` as the source of truth. In particular, inspect:

- `docs/openapi.json`
- `docs/frontend.md`
- `docs/frontend-progress.md`
- `docs/00_phase.md` through `docs/05_phase.md`
- `src/main/java/**` controller classes, request/response DTOs, services, security configuration, and relevant entities
- `src/main/resources/templates/{doctor,staff,admin}.html`
- `src/main/resources/static/js/{api-client,auth,doctor,staff,admin}.js`
- `src/main/resources/static/css/{style,portal}.css`
- landing-page CSS and relevant landing-page assets

Do not scan or read the entire repository indiscriminately. Start with the files above and follow only direct dependencies required to establish API behavior, DTO shape, role permissions, and business rules.

Do not assume a feature exists because it appears in an old plan. Verify it in the current source.

## A2. Preserve existing business rules

Do not weaken or bypass:

- Authentication, role checks, or authorization.
- Patient consent requirements for WhatsApp prescription delivery.
- Prescription lifecycle validation.
- Queue lifecycle and check-in rules.
- Booking and appointment rules.
- Audit logging.
- Existing validation and error handling.

Do not invent API routes, DTO fields, enum values, or response shapes. New backend endpoints are allowed only where a real product requirement cannot be satisfied by existing APIs.

## A3. No fake functionality

- No mock patients, prescriptions, queue entries, appointment records, users, or audit events.
- No hardcoded success responses.
- No fabricated prescription history.
- No UI controls that do nothing.
- Every visible action must call a real API or be clearly disabled with an explanation if the backend does not support it.
- Handle loading, empty, error, success, and unauthorized states.
- Preserve the existing API client/authentication behavior unless a demonstrated bug requires a fix.

---

# Part B — OpenAPI audit and correction

## B1. Compare OpenAPI against actual controller mappings

Enumerate all REST mappings from the current controller classes and compare them mechanically against `docs/openapi.json`.

For every endpoint verify:

- HTTP method and exact path.
- Path parameters and their formats.
- Query parameters, required/optional status, defaults, and constraints.
- Request content type.
- Request DTO schema and validation constraints.
- Response status codes.
- Response envelope (`ApiResponse<T>`) or direct response, as actually implemented.
- Response DTO schema, including nested objects and collections.
- Nullable fields and optional fields.
- Enum values.
- Authentication and role requirements.
- Cookie behavior for refresh/logout endpoints.
- Public endpoints and webhook authentication/signature behavior.

Do not treat frontend usage as proof that an API contract is correct. The controller, DTO, service behavior, and security configuration are authoritative.

## B2. Known mismatch to verify and fix

The current Twilio webhook controller is mapped as:

`POST /api/v1/webhooks/twilio/whatsapp`

The current `docs/openapi.json` appears to document:

`POST /api/v1/webhooks/twilio`

Correct the OpenAPI path to match the actual controller, including its `application/x-www-form-urlencoded` request format, `X-Twilio-Signature` header, and actual response behavior.

Also check that webhook documentation does not falsely describe it as an ordinary JSON endpoint.

## B3. DTO accuracy

Audit every request and response DTO against the OpenAPI schemas.

At minimum, verify the existing schemas for:

- Login and authentication.
- OTP send and verify.
- Booking and availability.
- Patient create/update/search/detail.
- Patient consent create/list/current.
- Walk-in registration.
- Queue listing and state transitions.
- Daily queue counter.
- Doctor availability.
- Prescription create, item add/remove, detail, finalize, void, and delivery status.
- Admin user create/list/activate/deactivate.
- Audit log listing.
- Twilio webhook.
- Public prescription PDF.

The current `UpdatePatientRequest` schema is expressed through `allOf` referencing `CreatePatientRequest`. Confirm that this exactly reflects the Java DTO and validation semantics. Correct it if not.

Do not omit DTO fields just because they are nullable. Do not add fields that the Java DTO does not expose.

## B4. Response wrappers and pagination

Several controllers return `ApiResponse<T>`. Document the actual response shape, including the nested `data` schema.

Verify whether Spring Data `Page<T>` responses are returned directly inside `ApiResponse.data`, and document the actual page fields used by the frontend (`content`, `totalPages`, `totalElements`, `number`, `size`, etc.).

Do not document a direct DTO if the controller actually returns an `ApiResponse` envelope.

## B5. Security documentation

Document the actual security behavior from `SecurityConfig` and method-level `@PreAuthorize` rules.

Clearly distinguish:

- Public booking availability.
- Public OTP send/verify and booking.
- Public prescription PDF.
- Login/refresh/logout.
- Authenticated `/me`.
- ADMIN-only functions.
- DOCTOR-only prescription operations.
- DOCTOR/STAFF patient and queue operations, as actually authorized.
- Twilio webhook signature validation.

Do not infer authorization from page visibility. Verify controller annotations and service rules.

## B6. How to keep OpenAPI maintainable

Prefer generating OpenAPI from Spring annotations and DTOs if the project already has springdoc configured. If the current `docs/openapi.json` is manually maintained, update it accurately and document the reproducible generation/update command.

Do not create a second competing API specification.

If annotations are missing, add appropriate `@Operation`, `@ApiResponse`, `@Parameter`, `@Schema`, and security annotations where useful, without changing runtime behavior.

At the end, verify that the generated or updated JSON parses successfully and that all controller endpoints are represented exactly once, apart from intentional aliases.

---

# Part C — Frontend API coverage audit

Create an endpoint coverage matrix in `docs/frontend-progress.md` or a new focused document such as `docs/frontend-api-coverage.md`.

For every backend API operation, record:

- Method + path.
- Role/access level.
- Frontend page/module that uses it.
- UI action or workflow.
- Status: implemented, partially implemented, intentionally backend-only, or missing.
- Reason for any endpoint not exposed in the UI.

Do not force every endpoint into every dashboard. For example, a Twilio webhook is backend-to-backend and should not have a user-facing dashboard button.

Audit all current API endpoints, not just the ones currently called by JavaScript.

Specifically check the following known areas:

### Authentication

- Login.
- Refresh-token flow.
- Logout.
- Current-user identity and role verification.
- Unauthorized/expired session behavior.

### Doctor

- Queue filtering, refresh, and lifecycle actions.
- Check-in where authorized.
- Start, complete, skip, and cancel behavior.
- Patient search and patient detail.
- Consultation and prescription creation.
- Prescription item add/remove.
- Prescription finalize/void.
- Prescription WhatsApp delivery and delivery status.
- WhatsApp consent state and consent history where appropriate.
- Doctor availability create/list/get/update/activate/deactivate/delete, according to actual authorization.

### Staff

- Queue list and filters.
- Check-in and other permitted queue actions.
- Patient search and detail.
- Walk-in registration using an existing patient.
- Walk-in registration creating a new patient, if supported.
- Patient create/update.
- Consent recording and consent history.
- Any other staff-authorized workflow found in the controllers.

### Admin

- User listing.
- User creation and temporary credential display.
- User activation/deactivation.
- Audit log listing, pagination, filtering, and refresh.

### Public landing page

- Availability lookup.
- OTP send and verify.
- Booking submission.
- Correct handling of validation errors, conflicts, and success response.

### Public/backend-only APIs

- Public prescription PDF access.
- Twilio webhook.
- Any other endpoint that is not intended to be called from a logged-in dashboard.

Implement missing frontend integrations for existing APIs where the workflow makes sense and the user's role is authorized.

Do not expose admin-only operations to doctors or staff.

---

# Part D — Critical missing capability: patient prescription history

## D1. Verified current limitation

The current doctor frontend:

- Loads patient details from `GET /api/v1/patients/{patientId}`.
- Loads a prescription for the active consultation using `GET /api/v1/prescriptions/queue-entry/{queueEntryId}`.
- Does not load a patient's historical prescriptions in the patient detail view.

The current prescription controller provides retrieval by prescription ID and queue-entry ID, but there is no verified patient-level prescription-history endpoint in the current controller mappings.

Therefore, this is not solvable by frontend changes alone.

## D2. Implement patient-level prescription history

Design and implement a secure, paginated API for a doctor to view a patient's historical prescriptions.

A reasonable route is:

`GET /api/v1/patients/{patientId}/prescriptions`

Use the existing project conventions. Before implementation, inspect the prescription entity, repository, service, DTOs, relationships, and authorization rules. Confirm the actual relationship from prescription to patient; do not infer it from the route name.

Requirements:

- DOCTOR-only access unless current project policy explicitly authorizes another role.
- Verify that the patient exists and is accessible.
- Return historical prescriptions for that patient, newest first.
- Use pagination; do not load an unbounded history.
- Include useful summary fields: prescription ID, queue entry ID, patient ID, doctor name/ID as appropriate, diagnosis, notes where appropriate, follow-up date, status, prescribed/finalized timestamps, and item summaries.
- Do not expose internal entities directly.
- Reuse existing response DTOs if appropriate; otherwise create a dedicated summary DTO.
- Avoid leaking data belonging to another patient.
- Respect prescription visibility and lifecycle rules.
- Include an appropriate empty result when no prescriptions exist.
- Return the standard `ApiResponse<T>` wrapper used by the project.
- Add OpenAPI documentation for the new route and DTO.
- Add tests for authorization, patient ownership/filtering, pagination, sorting, and empty history.

If a more suitable route or service pattern already exists in the codebase, follow it, but the doctor must be able to retrieve history by patient ID without needing a current queue entry.

## D3. Doctor UI for patient history

Add a real patient history section to the doctor workspace.

When a doctor opens a patient from the Patients area, show:

1. Patient identity and contact details.
2. A chronological visit/consultation history if the existing backend supports it. Do not invent a visit history if it does not.
3. Prescription history, newest first.
4. Each prescription's date, diagnosis, status, follow-up date, and medicine summary.
5. An action to open/view the full prescription.
6. Clear empty/loading/error states.
7. Pagination or a "Load more" interaction if history is paginated.

The full prescription view should show all relevant prescription details and items. Use the existing prescription detail endpoint where appropriate.

Do not let historical prescriptions accidentally become editable. Only the active eligible consultation should expose draft editing/finalization actions. Historical finalized prescriptions should be read-only. Preserve the existing void rules.

The doctor should be able to search for a patient and review prior prescriptions without first creating or selecting a new queue entry.

---

# Part E — Dashboard UX redesign

## E1. Design direction

The existing landing page is the visual reference. Reuse its brand identity, colors, typography, logo, visual assets, and overall feel.

However, the portals are operational software, not marketing pages. They need more structure, information density, hierarchy, and efficient workflows.

The doctor will spend much of the working day in this interface. Prioritize clarity, speed, discoverability, and low interaction cost over decorative effects.

Do not simply copy the landing page layout into the dashboards.

Use the existing CSS variables and assets where possible. Avoid introducing a new UI framework or large dependencies unless the project already uses one.

## E2. Shared portal design system

Create a consistent design system for doctor, staff, and admin:

- Consistent header and brand placement.
- Clear role identity and logged-in user controls.
- Persistent, easy-to-find primary navigation.
- Clear active navigation state.
- Consistent page title, subtitle, actions, and content layout.
- Responsive layout for desktop, tablet, and smaller screens.
- Consistent buttons, inputs, tables, badges, cards, modals, alerts, empty states, and loading states.
- Accessible color contrast, keyboard navigation, focus states, and labels.
- Avoid excessive gradients, oversized hero sections, huge whitespace, and unnecessary animation.
- Avoid inline CSS where reusable classes are appropriate.
- Avoid browser `alert()`/`confirm()` for routine workflows if a consistent in-app confirmation pattern can be implemented safely.

The design should feel like a polished extension of the landing page, not a different product.

## E3. Doctor dashboard — clinical workspace

The doctor dashboard needs the strongest UX improvement.

Organize it around the doctor's daily workflow. Consider:

- A clear daily overview with today's date and useful queue counts.
- Queue as the primary workspace.
- Patient search and patient records as a first-class navigation item.
- A dedicated consultation workspace.
- Prescription history accessible from every patient record.
- Availability management in a separate, easy-to-find section.
- Refresh and last-updated indicators.
- Search, filters, and clear queue statuses.
- Clear distinction between reserved, waiting, in-consultation, completed, skipped, and cancelled entries.
- Contextual actions based on the queue lifecycle.
- A consultation panel that does not feel cramped.
- A patient summary visible during consultation.
- Prior prescriptions accessible without leaving the current patient context.
- A clear read-only view for historical prescriptions.
- Strong visual hierarchy for diagnosis, notes, medicine items, follow-up, and prescription status.
- Consent status visible before WhatsApp prescription delivery.
- Delivery state and error feedback visible after requesting WhatsApp delivery.

Avoid putting every function into one long scrolling page or hiding important functions behind confusing tabs.

The doctor should be able to answer quickly:
- Who is next?
- Who is waiting?
- Who am I consulting?
- What is this patient's history?
- What did I prescribe previously?
- What action can I take now?

## E4. Staff dashboard — front desk workspace

Optimize for fast front-desk work:

- Today's queue should be the primary view.
- Quick patient search.
- Clear check-in action for eligible reserved appointments.
- Walk-in registration should be easy to reach and fast to complete.
- Existing-patient and new-patient walk-in flows should be clearly distinguished.
- Patient lookup and patient detail should be easy to access.
- Consent state and consent history should be understandable.
- Clear validation and duplicate/conflict feedback.
- Avoid making staff navigate through multiple unrelated tabs for routine registration and check-in.

Do not expose doctor-only prescription editing or admin-only user management.

If staff should not access prescription history under the existing security policy, do not expose it. Document the access decision. Do not weaken backend authorization merely to make the UI look complete.

## E5. Admin dashboard — administration and oversight

Make user and audit operations clear:

- User list with role and active status.
- Create-user flow with clear temporary-password handling.
- Activation/deactivation confirmation.
- Audit logs with readable filters, pagination, and timestamps.
- Clear indication of destructive or security-sensitive actions.
- Do not display temporary credentials after the user dismisses them.
- Do not add fake metrics or unsupported configuration controls.

The admin dashboard should be structured and efficient, not just two unorganized tables.

## E6. Navigation and layout

Use a coherent information architecture. A sidebar or compact persistent navigation may be more appropriate than the current tab-only layout, especially for the doctor.

Choose the layout based on actual workflows and screen width. Do not add navigation items that lead nowhere.

Keep the most frequently used actions immediately accessible.

---

# Part F — API integration and frontend engineering requirements

- Use the existing `ClinicApi` client for requests.
- Use the existing `ClinicAuth` flow and role verification.
- Do not duplicate token handling in individual page scripts.
- Preserve refresh-cookie behavior and in-memory access-token handling.
- Use actual DTO field names from the backend.
- Respect the `ApiResponse.data` unwrapping behavior in the shared API client.
- Escape untrusted user-provided values before inserting HTML.
- Prefer safe DOM APIs where practical.
- Prevent duplicate form submissions.
- Show useful API error messages without exposing stack traces or secrets.
- Handle 401, 403, 404, 409, 422/400, and server errors appropriately.
- Avoid unnecessary polling and stop polling when the page is hidden or the user logs out.
- Do not silently swallow API errors.
- Ensure every event listener and DOM reference matches the updated HTML.
- Check script loading order and avoid runtime errors from missing elements.
- Do not use fake data to fill gaps.

---

# Part G — Backend/API additions and scope control

During the API coverage audit, distinguish between:

1. Existing endpoint not integrated into frontend.
2. Existing endpoint integrated incorrectly.
3. Missing backend capability required by a real workflow.
4. Endpoint intentionally backend-only.
5. Endpoint intentionally restricted to another role.

Implement frontend integrations for category 1 and fix category 2.

For category 3, implement the smallest secure backend addition that satisfies the workflow. The patient prescription-history endpoint described above is a confirmed requirement.

For categories 4 and 5, do not add dashboard controls.

Do not invent broad features such as inventory management, billing, analytics, appointment rescheduling, or staff scheduling unless they are already part of the current backend requirements and supported APIs.

Do not alter unrelated business logic or database structures.

If a new database migration is required, use Flyway and follow the existing migration naming convention. Do not modify already-applied migrations.

---

# Part H — Verification

Do not claim that something works merely because the code was written.

Perform static verification:

- Confirm every referenced frontend endpoint exists in the backend or is explicitly documented as a planned addition.
- Confirm every controller endpoint appears in OpenAPI.
- Confirm OpenAPI paths and methods exactly match controller mappings.
- Confirm all referenced DTO schemas exist.
- Confirm response wrappers and DTO fields match actual Java types.
- Confirm frontend API calls use correct methods, paths, query parameters, and payload fields.
- Confirm role-specific actions match backend authorization.
- Confirm all dashboard navigation items work.
- Confirm there are no dangling buttons or dead links.
- Check JavaScript syntax.
- Check HTML element IDs against JavaScript references.
- Check CSS for responsive layout and obvious overflow.
- Add/update automated tests for new backend behavior and API contract where the project has an established testing pattern.

Do not run the test suite or build unless explicitly authorized. Write the tests and clearly mark them as not executed if you do not run them.

---

# Part I — Documentation and final report

Update:

- `docs/openapi.json`
- `docs/frontend-progress.md`
- `docs/frontend.md` if the implementation requirements need correction
- `docs/frontend-api-coverage.md` or an equivalent focused coverage document
- Any phase/progress document that tracks the current implementation

Final report must include:

1. OpenAPI audit result: total controller endpoints, documented endpoints, missing/mismatched endpoints, and DTO discrepancies found/fixed.
2. API coverage matrix location and summary.
3. Existing APIs newly integrated into the frontend.
4. New backend endpoints added, including DTOs and authorization.
5. Patient prescription-history workflow and how the doctor accesses it.
6. Doctor, staff, and admin UI changes.
7. Files created and modified.
8. Flyway migrations added, if any.
9. Tests written and whether they were executed.
10. Remaining gaps or decisions requiring approval.

Do not say "all APIs are implemented" unless the coverage matrix proves that every relevant user-facing API has a working UI workflow and every backend-only API is explicitly classified.

---

# Execution sequence

Execute in this order:

1. Targeted API/controller/DTO/security audit.
2. OpenAPI mismatch and schema correction.
3. Frontend API coverage matrix.
4. Implement the patient prescription-history backend endpoint securely.
5. Implement the doctor patient-history UI.
6. Integrate other existing but missing role-appropriate APIs.
7. Redesign doctor dashboard.
8. Improve staff dashboard.
9. Improve admin dashboard.
10. Static verification, tests, and documentation.

Work in small, coherent slices. Keep the application functional after each slice. Do not stop after the audit; complete the implementation.
