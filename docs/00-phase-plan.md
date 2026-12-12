# Phase-wise implementation plan

## Phase 00 — Flyway migrations
Existing: V1 foundation/identity and V2 patient/consent. Finalize Phase 03 entities, enums, relationships and constraints, then create V3. Include `daily_queue_counters`. Do not modify V1/V2. Exit: V3 matches the finalized JPA model and applies successfully.

## Phase 01 — Working hours and slot generation
Implement authorized GET/PUT working-hours APIs and public availability API. Support multiple periods per weekday, reject invalid/overlapping periods, dynamically generate fixed 20-minute slots, exclude past and occupied slots, and limit public booking to today/tomorrow in `Asia/Kolkata`. No AppointmentSlot table. Availability is not a reservation; booking must revalidate transactionally.

## Phase 02 — Walk-in registration and queue
Staff finds or creates Patient, allocates a queue number using the shared daily allocator, and creates QueueEntry with `source=WALK_IN`, `status=WAITING`, and no Appointment. Patient handling, counter increment and queue entry creation belong in one transaction.

## Phase 03 — Online booking with WhatsApp OTP
Use Twilio Programmable Messaging (WhatsApp) with backend-managed OTP. Verify OTP, revalidate slot, find/create Patient, allocate queue number, create Appointment and linked QueueEntry (`source=ONLINE_APPOINTMENT`, `status=RESERVED`), and consume OTP atomically. Twilio network calls must not occur inside the booking transaction.

## Phase 04 — Check-in and reservation lifecycle
Staff/doctor views today's reservations and expected-arrival deadlines. On-time check-in retains the reserved number, changes QueueEntry to `WAITING` and Appointment to `CHECKED_IN`. Missed reservations expire after the configured grace period. Never renumber or reuse queue numbers.
