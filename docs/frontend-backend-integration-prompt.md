# Antigravity Task: Integrate the New Backend Capabilities into the Existing Frontend

The backend has been updated to resolve the three previously documented gaps. The existing frontend redesign is complete and must be preserved. Your task is ONLY to integrate the newly supported API capabilities into the existing frontend.

## Non-negotiable constraints

1. Do not redesign the dashboards or change their overall visual system.
2. Do not modify the public landing page or any landing-page assets/styles/scripts.
3. Do not change backend code in this task. The backend changes are already supplied separately.
4. Do not break existing authentication, role guards, API client conventions, SSE, theme persistence, or dashboard behavior.
5. Inspect the actual updated backend source and `docs/backend-api-changes.md` before coding. Treat the controller and DTO source as authoritative if any documentation differs.
6. Implement this in three frontend slices. Update `docs/frontend-progress.md` after each slice and mark a slice COMPLETED only after the relevant UI and API behavior has been verified.
7. No fake data, simulated stock updates, client-side inventory calculations, or fake success messages.

## Slice 1 — Doctor: draft metadata editing and inventory-linked prescription items

### A. Edit draft metadata

New endpoint:

`PATCH /api/v1/prescriptions/{prescriptionId}`

Request sends all three keys because null clears the value:

```json
{
  "diagnosis": "...",
  "notes": "...",
  "followUpDate": "2027-01-15"
}
```

Requirements:
- Show an Edit action only while prescription status is `DRAFT`.
- Allow editing diagnosis, notes, and follow-up date.
- Send all three properties in the PATCH body, including explicit nulls for cleared values.
- Refresh the displayed prescription from the API response.
- Disable save while the request is pending.
- Display backend validation/conflict errors clearly.
- Do not offer editing for FINALIZED or VOID prescriptions.

### B. Link prescribed medicine to stock

Existing endpoint:

`POST /api/v1/prescriptions/{id}/items`

It now accepts optional `stockItemId`.

Requirements:
- Load available stock using the existing stock catalogue API and existing API client.
- When the doctor selects an inventory-backed medicine, submit its `stockItemId` along with the existing medicine fields.
- Keep manually entered/non-stock prescription items possible by omitting `stockItemId`.
- Do not assume a medicine is stock-linked based only on its displayed name.
- Do not deduct stock when the doctor adds a prescription item. Stock is deducted only when staff performs dispensing.
- Render `stockItemId`, `dispensedQuantity`, and `pendingQuantity` when returned by the API.
- Keep existing prescription create/add/remove/finalize/void/WhatsApp behavior intact.

Acceptance criteria:
- Draft metadata updates persist after reload.
- Finalized/void prescriptions cannot be edited.
- A selected stock item is linked by ID, not name matching.
- No stock is deducted during prescription authoring.

## Slice 2 — Staff: prescription handoff and dispensing

Staff must use the staff-specific APIs. Do not call the doctor-only `PrescriptionController` endpoints from the staff dashboard.

### A. Retrieve a finalized prescription for a queue visit

`GET /api/v1/staff/prescriptions/queue-entry/{queueEntryId}`

This returns a minimal staff-safe prescription view. It intentionally excludes diagnosis and clinical notes.

Requirements:
- Add a clear prescription/handoff action to the relevant staff queue or patient workflow.
- Retrieve the prescription by queue-entry ID.
- If the backend returns not found or not finalized, show an appropriate state. Do not fabricate a prescription.
- Display patient name and prescribed medicine details needed for dispensing.
- Display prescribed, dispensed, and pending quantities from the server response.

### B. Dispense a quantity

`POST /api/v1/staff/prescriptions/{prescriptionId}/items/{itemId}/dispense`

Request:

```json
{ "quantity": 4 }
```

Requirements:
- Allow staff to enter a positive quantity no greater than the server-provided pending quantity as a UX guard.
- The backend is authoritative for pending quantity and stock availability. Always handle 409/conflict responses, including insufficient stock.
- After a successful dispense, update the UI from the server response and/or refetch the staff-safe prescription.
- Show stock quantity after dispensing only when returned by the API.
- Prevent duplicate submissions while a request is in flight.
- Never calculate or mutate inventory locally.

### C. Dispensing history and reversal

History:

`GET /api/v1/staff/prescriptions/{prescriptionId}/items/{itemId}/dispensing`

Reverse one original dispense record:

`POST /api/v1/staff/prescriptions/{prescriptionId}/items/{itemId}/dispensing/{dispensingId}/reverse`

Requirements:
- Display the server-provided dispensing/reversal history.
- Only offer reversal for an original `DISPENSE` record that has not already been reversed.
- Require an explicit confirmation before reversal.
- After reversal, refetch the prescription and dispensing history.
- Clearly show that reversal restores stock and reduces the dispensed quantity.
- Do not let staff reverse an arbitrary stock movement; only use the prescription dispensing ledger endpoint.
- Handle conflicts safely if another user has already reversed the record.

Acceptance criteria:
- Staff can retrieve a finalized prescription for a queue entry.
- Staff can dispense a partial or complete quantity.
- Remaining pending quantity reflects backend data.
- Dispensing history is visible after page reload.
- A dispensing record can be reversed once, and the UI reflects the resulting state.
- Insufficient stock never produces a false success state.

## Slice 3 — Admin: server-side audit filtering

Updated endpoint:

`GET /api/v1/admin/audit-logs`

Supported parameters:
- `actorUsername` — case-insensitive contains
- `actorUserId` — exact UUID
- `action` — case-insensitive contains
- `entityType` — case-insensitive exact match
- `entityId` — exact match
- `from` — inclusive ISO-8601 instant
- `to` — exclusive ISO-8601 instant
- Existing `page`, `size`, `sort` pagination parameters

Requirements:
- Replace the misleading current-page-only search UI with real server-side filters.
- Add suitable filters for actor, action, entity type/ID, and date range.
- Send filter values as query parameters using the shared API client.
- Reset page to zero whenever filters change.
- Preserve pagination and sorting.
- Preserve current page while moving between pages with the same filters.
- Enforce the backend page-size limit of 200 in the UI.
- Do not claim the full audit history is searched unless the server filter request succeeds.
- Keep audit data admin-only.

Acceptance criteria:
- Search and filters operate across the complete server-side dataset, not only the loaded page.
- Pagination respects active filters.
- Empty results, invalid date ranges, and API errors are handled.

## Execution and reporting

Work in order: Slice 1, then Slice 2, then Slice 3.

For each slice:
1. Inspect only the relevant frontend files and updated backend DTO/controller contracts.
2. Implement the smallest necessary UI and API-client changes.
3. Keep existing styles and layout; add only small UI elements needed for these workflows.
4. Verify actual request payloads and response handling.
5. Run available JavaScript syntax checks and relevant browser/API checks.
6. Update `docs/frontend-progress.md` with files changed, endpoints used, verification performed, and unresolved issues.
7. Mark the slice COMPLETED only after verification. Otherwise mark BLOCKED or VERIFICATION FAILED.

At the end, report each slice's status, changed files, API requests added/changed, tests actually run, and anything NOT VERIFIED.

Do not touch the public landing page. Do not perform another dashboard redesign.
