# 02 — Patients, Booking, OTP & Queue Lifecycle

## Goal
Support patient identity, website appointment booking, clinic walk-ins and the daily queue with concurrency-safe allocation and clear lifecycle transitions.

## Patient model
- Patient phone is not unique; multiple family members may share a phone number.
- Patient consent is recorded by purpose. Prescription delivery uses `WHATSAPP_PRESCRIPTION_DELIVERY`.
- Do not assume phone number uniquely identifies a patient.

## Booking workflow
1. Patient selects an available date/time on the website.
2. Public booking flow sends WhatsApp OTP.
3. OTP is stored as a secure hash/HMAC, expires, and is subject to attempt/cooldown/rate limits.
4. After verification, booking revalidates availability transactionally.
5. Successful online booking creates Appointment + linked QueueEntry with `RESERVED` status.
6. Do not accept a queue number from the client.

## Availability rules
- One doctor in the initial release.
- 20-minute appointment slots.
- One appointment per slot.
- Use `Asia/Kolkata` for clinic date/time calculations.
- Booking is limited to today and tomorrow.
- Generate slots dynamically from doctor availability; do not persist a separate AppointmentSlot table unless the owner explicitly changes the design.
- Reject past, incomplete, overlapping or already occupied slots.
- Revalidate availability inside the booking transaction to prevent race conditions.

## Walk-in and queue workflow
- Staff creates/finds a patient and creates a `WAITING` QueueEntry.
- A walk-in has no Appointment.
- Online bookings reserve a queue number immediately but remain `RESERVED` until check-in.
- Queue number is unique per clinic date and never reused or renumbered.
- Queue allocation must be concurrency-safe at the database level; allocation and QueueEntry insert share one transaction.
- Check-in and expiry must be mutually exclusive under concurrency.
- After the configured grace period, a missed reservation loses priority; its Appointment becomes `NO_SHOW` and QueueEntry becomes `EXPIRED`. Do not delete or recycle the queue number.
- Walk-in priority and exact operational handling must follow the implemented queue state machine, not ad-hoc controller logic.

## Main domain relationship
`Patient → Appointment (online only) → QueueEntry (RESERVED)`  
`Patient → QueueEntry (WAITING; walk-in)`  
`QueueEntry → Consultation / Prescription`

## Important implementation constraints
- Keep Appointment and QueueEntry lifecycles separate.
- Queue number allocation must use a database-safe counter/atomic mechanism, not an in-memory counter.
- Use DB constraints/indexes to enforce uniqueness where possible.
- Keep transaction boundaries around state transitions and allocation.
- Do not call Twilio while holding the booking transaction open.

## Phase 02 acceptance checklist
- [ ] Patient create/find/update follows approved fields and access rules.
- [ ] OTP expiry, attempt limits, cooldown and rate limits are enforced.
- [ ] Slot generation respects clinic timezone, working hours and 20-minute duration.
- [ ] Booking rechecks availability transactionally.
- [ ] Walk-in and online booking produce the correct distinct queue states.
- [ ] Queue number uniqueness and concurrency behaviour are enforced by PostgreSQL.
- [ ] Check-in versus expiry race is safely handled.
- [ ] Audit events are written without exposing OTPs or clinical data.

## Status
The owner has reported patient/booking/queue work from the earlier implementation as integrated. Verify exact endpoint contracts, migrations and state transitions against source before extending this area.
