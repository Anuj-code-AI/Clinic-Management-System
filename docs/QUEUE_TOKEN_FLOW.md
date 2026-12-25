# Arrival-Based Queue Token Flow

## Rules

- Public online booking creates a `RESERVED` queue entry with `queue_number = NULL`.
- A walk-in receives the next daily token during registration and immediately enters `WAITING`.
- An online reservation receives the next daily token only when staff checks the patient in.
- Token allocation is atomic through `DailyQueueNumberAllocator` and shares the same daily counter as walk-ins.
- Appointment start time and booking creation time do not influence token order.
- Late patients who check in on their appointment date receive the next token. They are never inserted into an earlier position and existing tokens are never renumbered.
- An unchecked-in reservation expires at the end of its appointment date. Check-in remains restricted to the appointment date.

## API behavior

- `POST /api/v1/booking`: `queueStatus=RESERVED`, `queueNumber=null`.
- `POST /api/v1/walk-ins`: returns the immediately assigned `queueNumber`.
- `PATCH /api/v1/queue/{id}/check-in`: changes `RESERVED` to `WAITING` and returns the newly assigned `queueNumber`.
- `GET /api/v1/queue`: reserved entries have a null token; token-assigned entries sort by `queueNumber` ascending when requested with the default sort.

## Migration

`V12__assign_queue_number_on_checkin.sql` makes `queue_number` nullable, clears legacy tokens for online reservations that were never checked in, and reconciles daily counters to the highest token that was actually assigned to an existing queue entry.

Existing already-checked-in records retain their historical token numbers; the new allocation policy applies to future bookings/check-ins.
