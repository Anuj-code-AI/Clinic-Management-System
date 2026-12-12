# 04 — Staff Workflows, Walk-ins and Queue Management

## Goal

Enable clinic staff and the doctor to manage the daily patient arrival flow. Appointment booking and queue position remain distinct.

## Confirmed rules

- Check-in activates a queue entry; booking alone does not.
- Staff can check in booked patients.
- Walk-in patients can be registered/selected and added to queue by authorized staff.
- A booked patient's priority may expire after a configured grace period.
- Losing priority does not automatically cancel or delete the appointment.
- Queue ordering and status changes must be explicit and auditable.

## Scope

- Daily queue view.
- Check-in of booked appointments.
- Walk-in patient intake and queue entry.
- Queue status lifecycle (for example waiting, called, in consultation, completed, skipped/cancelled), finalized with clinic workflow.
- Doctor/staff queue actions.
- Grace-period handling for booked appointments.
- Queue ordering rules for booked and walk-in patients.
- Audit events and operational timestamps.

## Design decisions required

Before coding, confirm:
- grace period duration;
- whether late booked patients join the end of queue or retain a modified priority;
- staff permissions for reorder/skip/cancel;
- whether multiple queues or only one daily queue is needed;
- exact queue statuses and allowed transitions;
- how no-show is recorded;
- whether walk-in patient creation happens inline or through Phase 02 patient workflow.

Do not invent these rules. Ask the owner/clinic where unspecified.

## Implementation order

1. Inspect appointment and patient schemas from Phases 02–03.
2. Agree queue state machine and role permissions.
3. Design queue entry and any daily sequence/counter model.
4. Add Flyway migration and indexes.
5. Implement booked appointment check-in.
6. Implement walk-in queue entry using patient records.
7. Implement queue listing and staff/doctor actions.
8. Implement grace-period behavior as a deterministic business rule, not an uncontrolled background side effect.
9. Add audit events for check-in, walk-in, reorder and status transitions.
10. Add concurrency protection for queue number assignment and state transitions.
11. Add tests and update API/progress docs.

## Suggested API shape — confirm against existing conventions

- `GET /api/v1/queue/today`
- `POST /api/v1/appointments/{appointmentId}/check-in`
- `POST /api/v1/queue/walk-ins`
- `PATCH /api/v1/queue/{queueEntryId}/status`
- Optional reorder endpoint only if clinic workflow requires it.

## Audit actions

- `APPOINTMENT_CHECKED_IN`
- `WALK_IN_ADDED_TO_QUEUE`
- `QUEUE_STATUS_CHANGED`
- `QUEUE_REORDERED` if supported
- `APPOINTMENT_PRIORITY_EXPIRED` if this transition is persisted.

Avoid recording clinical details in queue audit metadata.

## Tests to write

- Booking does not create queue entry automatically.
- Valid appointment check-in creates exactly one queue entry.
- Duplicate check-in is idempotent or returns a controlled conflict.
- Walk-in can be queued by authorized staff.
- Unauthorized role cannot perform restricted queue action.
- Grace period behavior follows approved rule.
- Late arrival does not delete/cancel booking.
- Queue sequence assignment is safe under concurrent check-ins.
- Invalid state transitions are rejected.
- Audit events are persisted.

## Acceptance criteria

- [ ] Queue lifecycle and permissions approved.
- [ ] Booked check-in works.
- [ ] Walk-ins can be added.
- [ ] Grace-period rule is implemented without cancelling bookings.
- [ ] Queue actions are authorized and audited.
- [ ] Concurrency and state-transition tests are written.
- [ ] API and progress docs updated.

## Dependency

Requires Phase 02 patient records and Phase 03 appointment booking. Queue can be prototyped earlier only if it does not bypass the agreed patient/appointment models.
