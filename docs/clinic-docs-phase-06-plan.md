# 06 — Remaining Implementation Plan: Live Queue, Frontend, API Contract & Quality Gates

> **Purpose:** This document defines the next controlled implementation stage for the existing Clinic Management System.
>
> **Important:** Keep `00_phase.md` through `05_phase.md` unchanged. This is a new phase/roadmap document, not a replacement for the historical phase records. Update their status only if the owner explicitly asks and only with verified evidence.

## 1. Current baseline and working rules

The project is an existing Spring Boot modular monolith. Continue from the current source tree; do not scaffold a replacement project or redesign working domains.

- Preserve existing business rules, API paths, DTOs, response envelopes, security rules, Flyway history and frontend behaviour unless a verified defect or approved requirement requires a change.
- Do not invent endpoints, DTO fields, roles, queue states or workflow behaviour.
- Do not scan the entire repository indiscriminately. Inspect one relevant slice and its direct dependencies at a time.
- No mock data, fake success states, dead buttons or placeholder integrations.
- Do not claim compilation, tests, security checks or load tests passed unless they were actually executed and the output was inspected.
- Record every changed file and the reason for changing it.
- Prefer backward-compatible changes. Any breaking API change must be called out and justified before implementation.
- Keep database changes in new Flyway migrations. Never edit an applied migration.

### Existing domain rules to preserve

- Roles: `ADMIN`, `DOCTOR`, `STAFF`; no public registration.
- Online appointments are website-based and use WhatsApp OTP. WhatsApp is not the appointment-booking channel.
- WhatsApp prescription delivery is doctor-initiated and requires the appropriate patient consent.
- Clinic timezone is `Asia/Kolkata`; preserve the central time architecture.
- Queue numbers are allocated per clinic date and are not reused.
- Online bookings reserve a queue entry; staff check-in moves it into the active queue. Walk-ins enter the waiting queue through the existing workflow.
- Preserve the current queue state machine and concurrency protections.
- Prescription lifecycle, finalized-prescription immutability, patient access controls and audit logging must remain intact.
- Redis-backed rate limiting and the additional OTP phone/IP business-level controls must remain in place.

## 2. Empty Java files: inspect before deleting

The following files were reported as empty:

- `AppointmentMapper`
- `BookingReferenceGenerator`
- `BookingSlotValidator`
- `OtpConfiguration`
- `PrescriptionMapper`
- `WhatsAppConfiguration`

Do not delete them as a batch and do not fill them with speculative code.

For each file:
1. Check whether it is truly empty (no class/interface body, annotations, comments or generated content).
2. Search for imports, constructor injection, field injection, method calls, component scanning expectations and tests referencing its type.
3. Check the relevant feature's current implementation and configuration properties.
4. Decide and record one outcome:
   - **Keep and implement:** the class has a real responsibility required by current code or an approved upcoming feature.
   - **Keep as an intentional extension point:** only if there is a concrete near-term use and a clear owner; otherwise avoid empty placeholders.
   - **Delete:** no references, no runtime/configuration role, no tests or planned responsibility, and removal does not break compilation or component wiring.
5. After each deletion or implementation, compile the smallest relevant slice if possible, then run the project build when the owner authorizes it.

Guidance (not a decision without inspection):
- Mapper classes are optional. Keep them only if mapping is genuinely centralized or intended to be centralized; otherwise use the project's existing mapping convention.
- A booking reference generator is required only if the current booking workflow needs a generated reference not already provided by the entity/database/service.
- A slot validator is useful only if it owns reusable booking-slot validation that is not already correctly enforced in the service/domain/repository.
- OTP and WhatsApp configuration classes are useful when they bind and validate typed configuration properties or configure beans. Do not remove them merely because they currently contain little code.

## 3. Work sequence and deliverables

Complete these slices in order. Do not jump ahead and generate frontend code against an unverified API contract.

### Slice 0 — Documentation and baseline audit

**Goal:** Make the documentation accurately describe the current repository before new implementation begins.

Tasks:
1. Inspect `docs/00_phase.md` through `docs/05_phase.md` and preserve them.
2. Inspect the current controllers, DTOs, security configuration, queue and prescription services, Flyway migrations, frontend pages/scripts, and current `docs/` files using targeted reads only.
3. Create/update a concise `docs/README.md` (or `docs/implementation-status.md`) that links the phase documents and identifies the current source-of-truth documents.
4. Record what is implemented, partially implemented, not implemented, and not verified. Do not treat a previous progress note as proof of current source state.
5. Resolve the six empty Java files using the decision process in Section 2.

**Acceptance:** Existing phase documents remain intact; the documentation index is accurate; each empty file has a documented keep/implement/delete decision; no speculative code is added.

### Slice 1 — SSE design and implementation

**Goal:** Deliver relevant operational changes to connected doctor and staff dashboards without repeated full-page/manual refresh.

Create `docs/sse.md` before implementation. It must contain:
- Event catalogue and event payload schemas.
- Which state-changing operations publish which events.
- Which roles may subscribe.
- Reconnection and replay policy.
- Heartbeat, timeout, cleanup and connection limits.
- Multi-instance deployment strategy.
- Privacy and authorization rules.
- Fallback polling behaviour if SSE is disconnected.

#### Candidate event coverage to verify against actual APIs

| Domain event | Triggering operation (verify exact current route) | Intended subscribers | UI response |
|---|---|---|---|
| Patient created/updated/deactivated/activated | Existing patient create/update/activate/deactivate operations | Doctor and staff, subject to role permissions | Update patient search/results or show a non-sensitive change indicator |
| Walk-in registered | Existing walk-in registration operation | Doctor and staff | Add the new `WAITING` queue entry to the active queue |
| Appointment checked in | Existing queue check-in operation | Doctor and staff | Move the reservation into the active queue in the correct position |
| Queue entry skipped/cancelled/completed | Existing queue transition operations | Doctor and staff | Update/remove the entry according to the authoritative queue state |
| Consultation started/completed | Existing consultation/queue transition operations | Doctor and staff where operationally relevant | Update queue status and action availability |
| Prescription finalized/voided | Existing prescription finalize/void operations | Doctor and staff, with least-privilege payloads | Show prescription availability/status; staff can proceed with permitted medicine workflow |
| Dispensing/stock changed | Only if supported by the current inventory API | Staff and doctor where appropriate | Update stock/dispensing status |

This is a candidate matrix, not authorization to invent endpoints. Confirm every trigger and permission from the current controller and service code.

#### SSE architecture requirements

1. Use a dedicated, reusable SSE component/service (for example, `ClinicSseService`) so feature services can publish typed domain events without implementing emitter management themselves.
2. Keep controllers thin. Add an authenticated SSE subscription endpoint only after its exact route and role policy are agreed and documented.
3. Do not use one global broadcast stream for all users. Define clinic-wide operational events and role-scoped streams deliberately.
4. Authorize the subscription using the same authenticated identity and role model as the REST APIs. Do not accept a user ID or role from query parameters as proof of identity.
5. Do not put patient clinical details, prescription contents, phone numbers, OTPs, tokens or other sensitive data in event payloads. Send IDs and minimal event metadata; the client fetches authorized details through existing APIs.
6. Publish only after the database transaction commits. Do not emit an event for a transaction that later rolls back. Use an after-commit mechanism or a transactional outbox if durable delivery is required.
7. Treat SSE as a notification channel, not the source of truth. Clients must reconcile with the REST API after reconnecting or detecting a gap.
8. Use stable event names and event IDs. Define `Last-Event-ID` behaviour. If replay is not supported, explicitly send a resync-required event and have the client refetch authoritative queue state.
9. Handle emitter completion, timeout, error and disconnect; remove stale emitters and avoid memory leaks.
10. Send periodic heartbeat comments/events and configure proxy buffering/idle timeouts appropriately.
11. For multiple application instances, in-memory emitters alone are insufficient. Use Redis Pub/Sub or another shared event-bus mechanism to fan out events across instances, or explicitly constrain deployment to one instance until this is implemented.
12. Apply per-user/per-role connection limits and avoid leaking whether another patient's record exists.
13. Retain a slower polling fallback while SSE is disconnected. Do not remove polling until reconnection and fallback behaviour are verified.

**Acceptance:** A staff-created walk-in appears in the doctor queue without manual refresh; a doctor-triggered relevant change appears on the staff dashboard; queue changes remain FIFO and reflect server-authoritative ordering; unauthorized users cannot subscribe to restricted streams; reconnecting clients recover through a defined resync path.

### Slice 2 — OpenAPI update

**Goal:** Make `docs/openapi.json` match the actual backend contract after approved SSE/API changes.

Tasks:
1. Enumerate actual controller mappings and method-level security.
2. Compare every method/path, parameter, content type, request DTO, response DTO, status code and security requirement.
3. Include the SSE endpoint and document `text/event-stream`, event names, payload schemas and authorization.
4. Verify `ApiResponse<T>` wrappers and paginated response shapes against actual controller return types.
5. Verify Twilio webhook form encoding and signature header, public PDF behaviour, refresh cookie behaviour and all role restrictions.
6. Prefer the existing springdoc generation path if configured. If the JSON is manually maintained, document the exact reproducible update procedure.
7. Validate JSON syntax and all `$ref` targets. Confirm each actual operation is represented exactly once, apart from intentional aliases.

**Acceptance:** No undocumented real endpoint, no invented operation, no mismatched DTO or security description, and successful JSON/reference validation.

### Slice 3 — Frontend implementation plan

Create/update `docs/frontend.md` as an implementation specification before changing the UI.

#### Shared live queue requirements

- Doctor and staff dashboards must display a **queue-first operational view**, not a generic list of patients.
- The queue is a first-in-first-out line ordered by the server's queue date/queue number and current state. Do not sort by browser arrival time or local insertion order.
- Visually distinguish reserved/not-checked-in entries from active waiting entries and in-consultation/completed/skipped/cancelled/expired states.
- Display queue number, patient display name, relevant appointment/arrival information and current status. Avoid exposing unnecessary patient details.
- Use SSE for incremental notifications, then reconcile affected entries through authorized REST APIs.
- On initial page load, reconnect, missed event or SSE error, fetch the authoritative queue/counters.
- Prevent duplicate queue cards when the same event is received more than once.
- Preserve queue order after check-in, walk-in registration, skip, cancel, start and completion.
- Show connection state (connected/reconnecting/offline) without blocking normal work.
- Keep a manual refresh/retry action as a fallback.

#### Doctor dashboard

Design for repeated all-day use:
- Queue is the primary workspace and remains easy to scan.
- Clear next-patient/current-consultation focus.
- Fast access to patient details and historical prescriptions.
- Consultation and prescription entry should minimize navigation and unnecessary clicks.
- Clearly distinguish draft, finalized, void and delivery states.
- Display staff-originated queue/patient changes live.
- Use confirmation for destructive or irreversible actions.
- Preserve clinical readability, keyboard access, responsive behaviour and visible error states.

#### Staff dashboard

- Queue-first check-in and walk-in workflow.
- Fast patient search and patient registration.
- Clear reserved versus waiting distinction.
- Live updates when doctor starts/completes consultations or finalizes relevant prescription workflows.
- Medicine/dispensing interface only for capabilities actually supported by backend APIs.
- Do not create a fake stock or dispensing UI if backend support is incomplete.

#### Admin dashboard and public landing page

- Preserve working user-management/audit workflows and existing public booking flow.
- Do not redesign these areas unless a verified usability or correctness issue is in scope.
- Keep shared visual tokens and navigation consistent with the existing landing-page design.

**Acceptance:** `docs/frontend.md` includes page structure, workflows, API mapping, SSE event handling, loading/empty/error/offline states, responsive/accessibility requirements and a slice-by-slice implementation order.

### Slice 4 — Test plan

Create/update `docs/test.md` (or retain `docs/TESTING.md` and make it the canonical test plan; do not maintain two conflicting documents).

Cover:
- Unit tests for services, validators, mappers and event publication.
- MVC/controller tests for validation, response envelopes, status codes and authorization.
- PostgreSQL integration tests for Flyway, constraints, locking, queue allocation and concurrent state transitions.
- Redis integration tests for atomic rate limiting, expiry, concurrent requests, failure behaviour and multiple application instances.
- SSE tests for authorization, event delivery, after-commit semantics, disconnect cleanup, heartbeat, reconnect/resync and cross-instance fan-out.
- Frontend tests for queue ordering, duplicate events, reconnect, fallback polling and role-based visibility.
- End-to-end flows for public booking, OTP, check-in, consultation, prescription finalization and staff follow-up.
- Privacy tests ensuring clinical details, OTPs, tokens and secrets are not leaked in logs or SSE payloads.

For each applicable endpoint/method include:
1. Happy path.
2. Null/missing/blank and invalid input.
3. Boundary/edge cases.
4. Failure and dependency outage.
5. Duplicate/retry/idempotency.
6. Concurrency/race conditions.
7. Authentication/authorization/IDOR.
8. Rate limiting and abuse cases.

Do not generate a huge test suite in one pass. Implement and review one module/slice at a time. Do not run expensive tests unless authorized; clearly label written-but-not-run tests.

**Acceptance:** Every controller/service domain has a test inventory, with explicit gaps and execution status. Critical concurrency/security cases have integration tests rather than only mocks.

### Slice 5 — GitHub workflow, CI/CD and static analysis

Create `docs/workflow.md` before adding workflows.

Specify:
- Branch and pull-request checks.
- Java version and Maven wrapper usage.
- Build and test stages.
- PostgreSQL/Redis service containers for integration tests.
- Test reports and artifact retention.
- Dependency vulnerability checks and secret scanning.
- Code-quality analysis and SonarQube/SonarCloud configuration as applicable.
- Required secrets and repository variables, never committed to source.
- Environment separation and protected deployment approvals.
- Migration safety and backup/rollback expectations.
- Cache strategy and least-privilege workflow permissions.

Add GitHub Actions only after the plan is reviewed. Pin third-party actions to reviewed versions/SHAs where practical. Do not expose secrets to untrusted pull-request code.

#### SonarLint / SonarQube clarification

SonarLint (now commonly branded SonarQube for IDE) is an IDE feedback tool; CI quality gates are normally enforced through SonarQube Server or SonarCloud analysis. Document the actual selected product and configuration rather than claiming that installing SonarLint alone provides CI scanning.

#### “Krypton” tool

The requested “Krypton” check is not sufficiently identified in the current project documentation. Before adding a command or CI job, identify the exact product/repository, version, and intended scan type. Do not invent a tool invocation. If the intended tool is a security scanner, record its supported language/build integration and output format.

**Acceptance:** Workflow is reproducible, secrets are protected, test/analysis results are visible, and the selected static-analysis/security tools are named and configured accurately.

### Slice 6 — Verification and hardening

Run these only after implementation and with the required environment available:

1. Clean Maven compile/package.
2. Unit and MVC tests.
3. PostgreSQL/Flyway integration tests.
4. Redis integration and concurrency tests.
5. SSE functional and multi-instance tests.
6. Frontend lint/syntax and browser workflow tests.
7. OpenAPI parse/reference/operation coverage validation.
8. Security tests: role bypass, IDOR, CSRF/origin, CORS, JWT/refresh replay, rate-limit bypass, proxy-header spoofing, SSE subscription access, sensitive-data leakage, webhook signature validation and signed PDF URL abuse.
9. Static analysis and dependency vulnerability scan.
10. Load/stress tests for queue APIs, SSE connections, Redis rate limiting and database contention.
11. Failure tests: Redis unavailable, database unavailable, app restart, SSE disconnect, proxy timeout, Twilio timeout/retry and outbox recovery.
12. Backup/restore and deployment smoke test.

Record environment, command, tool version, result, report path and unresolved findings. Never label a test as passed if it was not run.

## 4. Required progress reporting

Maintain `docs/progress.md` (or update the existing progress file) with this structure after every slice:

| Field | Required entry |
|---|---|
| Slice | Exact slice number/name |
| Status | NOT STARTED / IN PROGRESS / BLOCKED / DONE |
| Scope | What was changed |
| Files | Exact created/modified/deleted paths |
| API impact | Routes/DTOs/security changed, or none |
| Database impact | Migration added, or none |
| Tests | Written, executed, command and exact result |
| Security | Checks performed and findings |
| Remaining | Concrete next items |

Do not mark a slice DONE merely because code was written. Use DONE only when its acceptance criteria are met and evidence is recorded.

## 5. Immediate execution order

1. Read this plan and the existing `00_phase.md`–`05_phase.md`.
2. Perform Slice 0 only: targeted documentation/source baseline and empty-file decisions.
3. Produce `docs/sse.md` and confirm event/API/role matrix before implementing SSE.
4. Implement SSE in small backend slices.
5. Update and validate OpenAPI against the final backend contract.
6. Finalize `docs/frontend.md`, then implement frontend integration and queue-first redesign.
7. Finalize the canonical test plan and implement tests slice by slice.
8. Add CI/static-analysis workflows from `docs/workflow.md`.
9. Execute security, load and reliability verification; record evidence and remaining risks.

**Do not start all tasks in parallel. Do not rewrite the existing project. Do not delete the old phase files.**
