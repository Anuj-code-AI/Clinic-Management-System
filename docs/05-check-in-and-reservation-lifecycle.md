# Phase 04 — Check-in and reservation lifecycle

An online booking creates a QueueEntry with Patient and Appointment links, `source=ONLINE_APPOINTMENT`, `status=RESERVED`, date and allocated number.

## Check-in
1. Staff/doctor views today's reservations, appointment time, reserved number and expected-arrival deadline.
2. Staff/doctor confirms arrival before the deadline.
3. QueueEntry changes `RESERVED` -> `WAITING`; Appointment changes to `CHECKED_IN`.
4. Keep the same queue number. Do not allocate another number.

## Expiry
If no check-in occurs before appointment time plus configured grace period:
- QueueEntry changes to `EXPIRED`.
- Appointment moves to an agreed terminal status (likely `NO_SHOW`; confirm before implementation).
- Number remains unused; no renumbering or reuse.
- Expiry must be idempotent and race-safe against check-in.

The grace-period duration/configuration and expiry trigger (scheduled job versus staff action) must be finalized before implementation.

## API outline
| Method | Endpoint | Access |
|---|---|---|
| GET | `/api/v1/queue/reservations/today` | Authorized staff/doctor |
| POST | `/api/v1/queue/{id}/check-in` | Authorized staff/doctor |

No public expiry endpoint is required.
