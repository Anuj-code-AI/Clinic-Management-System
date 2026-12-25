# Frontend Implementation Instructions — Stock Management & Prescription Dispensing

## Objective

Implement a complete **Stock Management** section from scratch. The current frontend does not contain a stock-management section. Add it to both the Doctor and Staff dashboards while preserving the existing dashboard architecture, visual design, authentication flow, API client, and SSE client.

Do not redesign or replace the existing dashboards. Do not modify the public landing page.

## 1. Existing frontend structure to preserve

- Doctor page: `src/main/resources/templates/doctor.html`
- Staff page: `src/main/resources/templates/staff.html`
- Doctor logic: `src/main/resources/static/js/doctor.js`
- Staff logic: `src/main/resources/static/js/staff.js`
- Shared API/auth client: `src/main/resources/static/js/api-client.js`
- Shared SSE client: `src/main/resources/static/js/sse-client.js`
- Shared portal styles: `src/main/resources/static/css/portal.css`

Use the existing `ClinicApi` methods (`get`, `post`, `patch`, etc.) and its response/error handling. Do not create a second fetch/authentication implementation. Follow existing DOM escaping helpers and loading/error/empty-state patterns.

## 2. Add a Stock Management navigation section

Add a new sidebar navigation item labelled **Stock Management** to both `doctor.html` and `staff.html`.

- Use a new tab key such as `stock` and a matching `id="tab-stock"` content panel.
- Add the new panel to the existing tab-switching logic in `doctor.js` and `staff.js`.
- Do not hide stock management behind the Patients or Queue tabs.
- Both Doctor and Staff can view stock details and use the existing stock create/update operations.
- Only Staff (and ADMIN if an admin stock UI exists) should see/use the **Manual Dispense** button. Do not show this button to Doctor.
- Keep the section responsive and consistent with the current portal cards, tables, buttons, modal, and alert styles.

## 3. Stock Management screen

Build these UI elements:

### Summary area
- Total active stock items.
- Low-stock item count.
- Out-of-stock item count.
- Expired item count (if any).

### Stock table
Display:
- Medicine/item name
- Unit
- Quantity on hand
- Reorder level
- Expiry date
- Stock status: In Stock / Low Stock / Out of Stock / Expired
- Actions

Include:
- Search by item name.
- Filter for All / Low Stock / Out of Stock / Expired.
- Refresh action.
- Clear loading, empty, and error states.
- A clear warning when an item is expired or has zero quantity.

### Create stock item
Provide a modal/form with:
- Name (required)
- Unit (required; examples: tablet, capsule, bottle, strip, ml, pack)
- Reorder level (non-negative integer)
- Expiry date (optional)

API:
- `POST /api/v1/stock/items`
- Body: `{ "name": "...", "unit": "...", "reorderLevel": 5, "expiryDate": "YYYY-MM-DD" }`
- `expiryDate` may be `null` when omitted.

### Receive stock
Provide an explicit **Receive Stock** action for an item. Ask for a positive quantity and optional reason/batch note.

API:
- `POST /api/v1/stock/items/{itemId}/movements`
- Body: `{ "type": "RECEIVE", "quantity": 20, "reason": "Supplier delivery" }`

### Adjust stock
Provide an explicit adjustment action. Require a direction (increase/decrease), positive quantity, and a mandatory reason.

API:
- `POST /api/v1/stock/items/{itemId}/movements`
- Increase body: `{ "type": "ADJUST", "quantity": 2, "increase": true, "reason": "Physical count correction" }`
- Decrease body: `{ "type": "ADJUST", "quantity": 2, "increase": false, "reason": "Physical count correction" }`

### Write off stock
Provide a write-off action with quantity and mandatory reason (expired, damaged, etc.).

API:
- `POST /api/v1/stock/items/{itemId}/movements`
- Body: `{ "type": "WRITE_OFF", "quantity": 2, "reason": "Expired stock" }`

### Movement history
Each stock row should have a History action opening a modal/drawer with the latest movements:
- Timestamp
- Type
- Quantity delta (+/-)
- Quantity after movement
- Reason
- Performed by user ID (display only if useful; do not invent a user name)

API:
- `GET /api/v1/stock/items/{itemId}/movements`

## 4. Manual Dispense — Staff only, independent of prescriptions

Add a clearly visible **Manual Dispense** button on each stock item row in the Staff Stock Management section.

This is for cases where staff physically hand medicine to a patient without recording it against a prescription. It must be independent of prescription dispensing.

On click, open a confirmation modal showing:
- Selected stock item name
- Current available quantity
- Quantity to dispense (positive integer)
- Mandatory reason/notes (e.g. "Walk-in purchase", "Doctor verbal instruction", "Clinic use")
- Confirm and Cancel buttons

API:
- `POST /api/v1/stock/items/{itemId}/manual-dispense`
- Body: `{ "quantity": 2, "reason": "Walk-in issue" }`

Rules:
- Backend performs the stock deduction atomically.
- Never allow a quantity above current available stock.
- Do not allow zero or negative quantities.
- On success, refresh the stock table, summary counts, and movement history.
- Show the returned movement result and new quantity.
- This action must not create, update, link, or otherwise modify any prescription or prescription-dispensing record.
- Do not call the generic movement endpoint with `type: "DISPENSE"` for this button. Use the dedicated manual-dispense endpoint above.

## 5. Prescription dispensing rules — Staff dashboard

The existing Staff queue already has a **Dispense / Rx** action and prescription modal. Extend that existing flow; do not create a second prescription workflow.

### Access rule
- Staff can load a prescription only after the queue entry status is `COMPLETED` and the prescription status is `FINALIZED`.
- The backend enforces this. Handle 409 responses with a clear message.
- Keep the pharmacy-facing response limited to medicine details. Do not expose diagnosis or clinical notes in the staff dispensing UI.

API:
- `GET /api/v1/staff/prescriptions/queue-entry/{queueEntryId}`

### Prescription item display
For every medicine show:
- Exact medicine name written by the doctor
- Dosage, frequency, duration, instructions
- Prescribed quantity
- Quantity actually dispensed
- Pending/unfulfilled quantity
- Dispensing status: Open / Closed

The backend response now includes `dispensingClosed` on each prescription item.

### Dispense a prescription item
Only show the prescription **Dispense** action when:
- `dispensingClosed === false`
- The item has an associated/selected valid inventory item
- There is stock available

If the medicine is not linked to a stock item, staff may explicitly select an appropriate stock item from the stock list at the time of dispensing. Never silently auto-match by medicine name. The medicine name in the prescription must remain unchanged.

API:
- `POST /api/v1/staff/prescriptions/{prescriptionId}/items/{itemId}/dispense`
- Body: `{ "quantity": 3, "stockItemId": "UUID" }`
- `stockItemId` is required when the prescription item has no existing stock association.

Important: **one dispensing submission closes that prescription line permanently**, even if the staff dispenses less than the prescribed quantity. The unfulfilled remainder is historical only and cannot be dispensed later.

Example: prescribed 8, staff records actual dispensing of 6. The line becomes closed, `dispensedQuantity = 6`, `pendingQuantity = 2`, `dispensingClosed = true`. Do not offer another dispense action for the remaining 2.

### Close an item without dispensing
For an item that is not available in inventory (for example, medicine D that has never been entered into stock), staff must be able to close it as **Not Dispensed**. This must not block any other medicine or the consultation workflow.

- Show **Close as Not Dispensed** when `dispensingClosed === false` and staff cannot/will not dispense the item.
- Ask for confirmation because the remaining quantity becomes permanently unfulfillable.
- Do not require a stock item ID.

API:
- `POST /api/v1/staff/prescriptions/{prescriptionId}/items/{itemId}/close-undispensed`
- No request body required.

After successful closure:
- Refresh the prescription data.
- Show status `Closed — Not Dispensed` if `dispensedQuantity === 0`, or `Closed — Partially Dispensed` if some quantity was dispensed.
- Never show a future dispense button for that line.

### Dispensing history and reversal
Keep the existing dispensing history and reversal workflow where present:
- `GET /api/v1/staff/prescriptions/{prescriptionId}/items/{itemId}/dispensing`
- `POST /api/v1/staff/prescriptions/{prescriptionId}/items/{itemId}/dispensing/{dispensingId}/reverse`

A reversal restores stock and records an audit/history entry. It does **not** reopen the prescription line. Do not show a new dispense action after reversal; the line remains closed.

## 6. Prescription and inventory must remain independent

This is a hard business rule:

- A doctor can prescribe a medicine whether or not it exists in stock.
- A medicine with zero stock must not block adding an item, saving a draft, finalizing a prescription, completing a consultation, or viewing the prescription.
- Preserve the exact medicine name and quantity entered by the doctor. Never replace the prescription name with the stock catalogue name.
- Prescription creation/finalization must not deduct stock.
- A prescription item without a stock item ID is valid.
- If medicine D has never been entered into stock, it simply has no inventory row. Do not create a fake stock item or a zero-quantity stock item automatically.
- Closing or leaving a pending prescription quantity does not create stock or affect other prescription items.
- Manual Dispense is a separate stock operation and must never change prescription quantities.

Example:

| Medicine | Prescribed | Initial stock | Actual prescription dispense | Final stock | Prescription pending | Closed |
|---|---:|---:|---:|---:|---:|---|
| B | 5 | 6 | 5 | 1 | 0 | Yes |
| C | 8 | 7 | 7 | 0 | 1 | Yes |
| D (not in catalogue) | 10 | Not applicable | 0 | Not applicable | 10 | Yes, after Close as Not Dispensed |

The prescription remains B=5, C=8, D=10. Stock only changes for actual recorded stock dispensing. C's remaining 1 and D's 10 are never dispensed later.

## 7. SSE refresh behavior

The backend publishes `STOCK_UPDATED` events to Doctor and Staff after stock changes. Integrate with the existing `sse-client.js` rather than opening a second stream.

When `STOCK_UPDATED` is received:
- If the Stock Management tab is active, refresh stock list and summary counts.
- If a movement history modal for that item is open, refresh its history.
- If a staff prescription dispensing modal is open, refresh the stock selector/availability and prescription item state as appropriate.
- Do not create duplicate SSE connections if the existing dashboard already owns one.

## 8. API response handling

Stock and prescription endpoints use the project's `ApiResponse` wrapper. Follow `api-client.js` conventions for extracting response data and displaying errors. Do not assume raw JSON arrays if the shared client unwraps the response.

Expected endpoints:

| Purpose | Method | Endpoint |
|---|---|---|
| List active stock | GET | `/api/v1/stock/items` |
| List low stock | GET | `/api/v1/stock/items/low` |
| Create stock item | POST | `/api/v1/stock/items` |
| Receive / adjust / write off | POST | `/api/v1/stock/items/{id}/movements` |
| Movement history | GET | `/api/v1/stock/items/{id}/movements` |
| Manual dispense | POST | `/api/v1/stock/items/{id}/manual-dispense` |
| Staff prescription | GET | `/api/v1/staff/prescriptions/queue-entry/{queueEntryId}` |
| Prescription dispense | POST | `/api/v1/staff/prescriptions/{prescriptionId}/items/{itemId}/dispense` |
| Close undispensed remainder | POST | `/api/v1/staff/prescriptions/{prescriptionId}/items/{itemId}/close-undispensed` |
| Dispensing history | GET | `/api/v1/staff/prescriptions/{prescriptionId}/items/{itemId}/dispensing` |
| Reverse dispensing | POST | `/api/v1/staff/prescriptions/{prescriptionId}/items/{itemId}/dispensing/{dispensingId}/reverse` |

## 9. Security and UX requirements

- Never put access tokens in query strings.
- Never store tokens in localStorage if the existing auth architecture does not do so.
- Do not bypass role checks in the UI; backend remains authoritative.
- Use confirmation for stock deductions, write-offs, manual dispense, close-undispensed, and reversal.
- Disable submit buttons while requests are in flight to prevent duplicate submissions.
- Display backend validation/conflict messages clearly.
- Escape all server-provided strings before inserting them into HTML.
- Keep keyboard-accessible labels, focus behavior, and modal close controls.
- Do not display sensitive diagnosis or notes in Staff prescription views.

## 10. Implementation order

1. Inspect the current doctor/staff tab-switching, modal, API client, and SSE patterns.
2. Add the Stock Management sidebar item and empty panel to both dashboards.
3. Implement stock list, search/filter, summary, and refresh.
4. Implement create item, receive, adjust, write-off, and movement history.
5. Implement Staff-only Manual Dispense with confirmation and refresh behavior.
6. Extend the existing Staff prescription modal to display `dispensingClosed` and pending quantities.
7. Add Close as Not Dispensed and suppress further dispense actions after closure.
8. Ensure prescription dispensing, manual stock dispensing, and reversals remain separate.
9. Integrate `STOCK_UPDATED` with the existing SSE connection.
10. Verify the acceptance checklist below. Do not mark an item complete unless implemented.

## 11. Acceptance checklist

- [ ] Doctor dashboard has a Stock Management section.
- [ ] Staff dashboard has a Stock Management section.
- [ ] Both roles can view stock list, low stock, quantities, expiry, and movement history.
- [ ] Both roles can perform permitted stock create/receive/adjust/write-off operations.
- [ ] Staff has a Manual Dispense button; Doctor does not.
- [ ] Manual dispense deducts stock and creates a movement/audit record without touching prescription data.
- [ ] Insufficient stock is rejected; stock never becomes negative.
- [ ] Doctor can prescribe a medicine that is not in stock.
- [ ] Doctor can prescribe a medicine with zero stock.
- [ ] Prescription text and prescribed quantities remain exactly as entered.
- [ ] Creating/finalizing a prescription never deducts stock.
- [ ] Staff sees finalized prescriptions only after consultation completion.
- [ ] Staff can close a missing/unavailable medicine as Not Dispensed without blocking other lines.
- [ ] One prescription dispense submission closes that line permanently, even when partially fulfilled.
- [ ] Closed pending quantity can never be dispensed later.
- [ ] Reversal restores stock but does not reopen the prescription line.
- [ ] SSE stock updates refresh the relevant views without duplicate connections.
- [ ] Public landing page and unrelated dashboard workflows remain unchanged.


---

# 11. Queue Token Flow — Arrival-Based Token Assignment (New Backend Contract)

## Core rule

**An online booking does not receive a queue token. A token is allocated only when a patient physically arrives and is checked in, or when staff registers a walk-in.** Appointment time and booking creation time must never determine token order.

The backend is authoritative. Do not generate, predict, reserve, or locally increment token numbers in JavaScript.

## Expected behavior

Example arrival sequence:

| Arrival sequence | Patient | Visit type | Appointment time | Action | Token |
|---:|---|---|---|---|---:|
| 1 | Patient 1 | Walk-in | — | Staff registers walk-in | 1 |
| 2 | Patient 2 | Walk-in | — | Staff registers walk-in | 2 |
| 3 | Patient 3 | Online | 10:20 | Staff checks in at 10:00 | 3 |
| 4 | Patient 4 | Walk-in | — | Staff registers walk-in | 4 |
| 5 | Patient 5 | Online | 10:40 | Still has not arrived | No token |

If Patient 5 arrives late and staff checks them in after Patient 4, Patient 5 receives token 5. Do not insert them between earlier entries based on their 10:40 appointment time. Do not renumber anyone who already has a token.

## Booking confirmation — public landing page

Endpoint remains:
- `POST /api/v1/booking`

Response behavior:
- `queueStatus` is `RESERVED`.
- `queueNumber` is `null`.
- Display booking reference, appointment date/time, and appointment status.
- Hide any token row when `queueNumber` is null.
- Add explanatory text: “Your queue token will be assigned when you arrive and clinic staff checks you in.”
- Never display “Token #null”, “Token 0”, or a fabricated token.

## Walk-in registration — Staff portal

Endpoint remains:
- `POST /api/v1/walk-ins`

A successful response contains the actual `queueNumber` because walk-ins receive a token immediately. Display it as `Token #N` and confirm registration only after API success.

## Online appointment check-in — Staff portal

Endpoint remains:
- `PATCH /api/v1/queue/{queueEntryId}/check-in`

On successful check-in:
- The response queue entry changes from `RESERVED` to `WAITING`.
- The response contains the newly assigned `queueNumber`.
- Show a success notification with that token, e.g. “Patient checked in. Token #3 assigned.”
- Refresh the queue, token counter/KPI, and any reservation list.
- Do not calculate the next token in the frontend.

Late arrival behavior:
- A patient may check in on their appointment date even if their appointment start time has passed.
- The backend assigns the next token at check-in time.
- The patient is not inserted into an earlier position based on the booked slot.
- Reservations that remain unchecked-in expire at the end of their appointment date, not shortly after their appointment slot. The frontend should show expired/no-show state when the backend returns it.
- Check-in on a different calendar date remains disallowed.

## Queue screen — Staff and Doctor dashboards

The queue API remains:
- `GET /api/v1/queue?date=YYYY-MM-DD&page=0&size=50&sort=queueNumber,asc`

Queue entry fields:
- `queueNumber`: nullable. `null` means the online reservation has not checked in and has no token.
- `status=RESERVED`: appointment exists but patient has not checked in; it is not an active waiting-queue member.
- `status=WAITING`: patient has arrived and has a token.
- `status=IN_CONSULTATION`, `COMPLETED`, `SKIPPED`, etc.: retain the assigned token as historical queue identity.
- `checkedInAt`: populated after online check-in; walk-ins use their registration/creation time for arrival context.

UI requirements:
1. Split the view into an **Active Queue** (WAITING, IN_CONSULTATION, and other token-assigned entries) and **Appointments / Not Arrived** (RESERVED entries). A simple filter/tab is acceptable; do not mix RESERVED rows into the numbered queue as if they had tokens.
2. Active Queue must sort by numeric `queueNumber` ascending. Never sort it by appointment time or booking creation time.
3. For RESERVED rows, show appointment time if available and a `Not Arrived` / `Reserved` status. Do not render a token pill with `null`.
4. The Check In button is available for eligible RESERVED rows. After a successful check-in, move the row into Active Queue using the token returned by the backend.
5. The token counter displays the last allocated token, not the number of bookings. It increments on walk-in registration and online check-in only.
6. Preserve the existing actions, role restrictions, status transitions, search, filters, pagination, SSE refresh, and responsive design.
7. If a filter is set to `RESERVED`, show only not-arrived reservations. If no status filter is set, still visually separate reserved entries from token-assigned queue entries.

## SSE / refresh

Use the existing SSE connection. After `WALK_IN_REGISTERED` or `QUEUE_ENTRY_CHECKED_IN`, refresh:
- Queue list and active queue order.
- Reserved/not-arrived list.
- Last-token counter/KPI.

Do not open a duplicate SSE stream. Also refresh after the user manually refreshes or changes the selected date/status filters.

## Critical acceptance tests for Antigravity

- [ ] Booking an online appointment creates a `RESERVED` entry with `queueNumber=null`.
- [ ] Booking multiple online appointments does not increment the daily token counter.
- [ ] First walk-in registered that day receives token 1.
- [ ] Second walk-in receives token 2.
- [ ] An online patient who arrives and is checked in next receives token 3, regardless of their booked slot time.
- [ ] Next walk-in receives token 4.
- [ ] A later-arriving online patient receives token 5 even if their appointment slot is earlier/later than other patients; no insertion or renumbering occurs.
- [ ] A late patient can still check in on the appointment date and receives the next token.
- [ ] An unchecked-in reservation expires only after its appointment date ends.
- [ ] No screen displays a null/zero/fake token for a RESERVED patient.
- [ ] Active queue order is numeric token order, not appointment-time order.
- [ ] The public booking success page explains that token assignment happens at arrival/check-in.
