# Queue and Frontend Implementation Progress

## Completed Slices

### Slice 1 — Queue backend audit and implementation
- Audited `QueueEntry`, `QueueEntryRepository`, `QueueServiceImpl`, `QueueController`, `QueueEntryResponse`, `DailyQueueNumberAllocator`, `DailyQueueCounterServiceImpl`, `WalkInServiceImpl`, `AppointmentBookingServiceImpl`, `QueueReservationExpiryServiceImpl`, and `V12__assign_queue_number_on_checkin.sql`.
- Verified arrival-based token allocation:
  - Online booking (`AppointmentBookingServiceImpl`) creates `RESERVED` `QueueEntry` with `queueNumber = null`.
  - Walk-in (`WalkInServiceImpl`) and online check-in (`QueueServiceImpl.checkIn`) atomically increment `daily_queue_counters` via PostgreSQL `INSERT ... ON CONFLICT DO UPDATE ... RETURNING last_allocated_number`.
  - Late arrivals on the appointment date receive the next available token at check-in without inserting or renumbering.
- Changed files:
  - `src/main/java/com/clinic/model/entity/QueueEntry.java`: Removed `nullable = false` from `queueNumber` to match `V12__assign_queue_number_on_checkin.sql`.
  - `src/main/java/com/clinic/dto/response/QueueEntryResponse.java`: Added `appointmentStartTime`, `appointmentEndTime`, and `bookingReference` so the UI can display appointment time separately from queue token.

### Slice 2 — Queue backend verification
- Created `src/test/java/com/clinic/service/QueueTokenWorkflowTest.java` covering:
  - Online booking creates `RESERVED` entry with `queueNumber = null` and no allocator call.
  - Walk-in registration allocates the next daily token immediately.
  - Online check-in assigns the next token, sets `checkedInAt`, marks appointment checked-in, and exposes appointment time in `QueueEntryResponse`.
  - Late check-in on the same appointment date receives the next token without renumbering.
  - Repeated check-in throws `ResourceConflictException` without allocating another token.
  - Simultaneous walk-in and check-in arrivals receive distinct sequential tokens with zero duplicates.
  - `WAITING` queue query excludes `RESERVED` entries.
- Tests were not executed locally per instructions.

### Slice 3 — Frontend queue implementation
- Updated `src/main/resources/templates/landing-page.html` and `src/main/resources/static/js/landing.js`:
  - Show explanatory note ("Your queue token will be assigned when you arrive and clinic staff checks you in.") when `queueNumber` is `null`.
- Updated `src/main/resources/templates/staff.html` and `src/main/resources/static/js/staff.js`:
  - Split `#tab-queue` into **Active Queue (Token Order)** (sorted by numeric `queueNumber` ascending) and **Appointments / Not Arrived** (`RESERVED` entries, no token pill).
  - Display appointment time (`appointmentStartTime`/`appointmentEndTime`) and `bookingReference` separately from queue token.
  - Show `"Patient checked in. Token #N assigned."` on check-in and refresh queue after walk-in registration.
- Updated `src/main/resources/templates/doctor.html` and `src/main/resources/static/js/doctor.js`:
  - Separated `#reserved-strip-wrap` (**Appointments / Not Arrived**) from `#queue-strip-wrap` (numeric token-ordered active queue).
  - Replaced `#null`/`#—` on un-arrived entries with `Not Arrived` / `No Token` and displayed appointment time separately.

### Slice 4 — Stock Management UI
- Created `src/main/resources/static/js/stock-ui.js` (`window.ClinicStockUi.mount`):
  - Summary KPIs: Active Items, Low Stock, Out of Stock, Expired.
  - Search by item name, filter (`All`, `Low Stock`, `Out of Stock`, `Expired`), refresh, loading/empty/error states, and expired/zero-stock warnings.
  - Modals for Create Item (`POST /api/v1/stock/items`), Receive (`RECEIVE`), Adjust (`ADJUST` with increase/decrease & mandatory reason), Write Off (`WRITE_OFF` with mandatory reason), and Movement History (`GET /api/v1/stock/items/{id}/movements`).
  - Staff-only Manual Dispense modal (`POST /api/v1/stock/items/{id}/manual-dispense`), hidden from Doctor (`allowManualDispense: false`).
  - Integrated `STOCK_UPDATED` SSE refresh for active Stock tab and open Movement History modal.
- Added **Stock Management** sidebar tab and `#tab-stock` panel to `staff.html` + `staff.js` and `doctor.html` + `doctor.js`.

### Slice 5 — Prescription and dispensing UI
- Updated `src/main/resources/static/js/staff.js`:
  - Restricted `Dispense / Rx` queue button to `COMPLETED` consultations and handled `409` responses clearly.
  - Added `dispensingClosed` status badges (`Open`, `Closed — Not Dispensed`, `Closed — Partially Dispensed`, `Closed — Dispensed`).
  - Added explicit stock item selector for unlinked prescription items (no silent auto-matching) with `{ quantity, stockItemId }` payload and confirmation.
  - Added **Close as Not Dispensed** (`POST /api/v1/staff/prescriptions/{prescriptionId}/items/{itemId}/close-undispensed`) with confirmation and permanent line closure.
  - Suppressed further dispense actions once `dispensingClosed === true` (including after reversal).
  - Refreshes stock selector and prescription modal on `STOCK_UPDATED` SSE events.
- Verified `src/main/resources/static/js/doctor.js` preserves free-text medicine entry, allows unstocked/zero-stock medicines, and never deducts stock on creation or finalization.

### Slice 6 — Final integration review
- Verified backend API contracts (`PrescriptionDispensingController`, `DispensePrescriptionItemRequest`, `PrescriptionItemResponse`, `StockController`, `StockDtos`, `QueueEntryResponse`) match frontend payloads and response handling.
- Ran `node --check` on `stock-ui.js`, `staff.js`, `doctor.js`, and `landing.js` (all exited 0).

## Pending Slices
- None. All 6 slices completed.

## Known Issues
- None.
