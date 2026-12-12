# 03 — Public Appointment Booking and WhatsApp OTP

## Goal

Allow a patient to book an appointment through the clinic website, verifying their phone with WhatsApp OTP. WhatsApp is used for OTP verification only in this phase—not as a booking conversation channel.

## Confirmed booking rules

- One clinic and one doctor for the initial release.
- 20-minute appointment slots.
- Exactly one booking per slot.
- Booking is allowed only for today or tomorrow, interpreted in `Asia/Kolkata`.
- No past booking and no booking beyond tomorrow.
- Booking confirmation is separate from queue entry.
- A booking does not automatically become an active queue entry.
- Patient phone number is not unique; families can share a number.
- Website is the booking interface. Do not redirect booking requests into WhatsApp chat.

## Scope

- Doctor availability/schedule configuration required to calculate bookable slots.
- Blocked slots/leave/clinic closure handling.
- Public slot availability endpoint.
- Public booking request and confirmation endpoints.
- WhatsApp OTP challenge, send and verification.
- OTP expiry, attempt limits, resend cooldown and abuse protection.
- Booking persistence and cancellation rules only if confirmed by owner.
- Idempotency/concurrency protection to prevent double booking.
- Patient matching/creation behavior integrated with Phase 02.
- Audit and operational events.

## Implementation order

1. Confirm clinic opening hours, working days, breaks, holidays and booking cut-off policy.
2. Confirm how public booking identifies an existing patient versus creates a new patient.
3. Design doctor availability, blocked slots, OTP challenge, booking and booking-attempt models.
4. Add Flyway migration.
5. Implement timezone-safe slot calculation using `Asia/Kolkata`.
6. Implement availability API.
7. Implement OTP service using WhatsApp provider. Store OTP securely (hash where feasible); never log raw OTP.
8. Add rate limits for phone, IP, challenge and resend.
9. Implement OTP verification and challenge lifecycle.
10. Implement booking transaction with database-level uniqueness/locking so two simultaneous requests cannot reserve the same slot.
11. Add idempotency handling for client retries.
12. Implement public booking API and response contract.
13. Add security matchers that permit only the intended public endpoints.
14. Add audit, tests and documentation.

## Important concurrency rule

A pre-check that a slot is available is not enough. Two requests can race. Enforce uniqueness/locking in the database transaction so only one booking wins. Return a safe conflict response to the losing request.

## Security and privacy

- Public endpoints must be narrowly allow-listed.
- OTP must expire and have limited attempts.
- Resend must have cooldown and rate limits.
- Do not reveal whether a phone number already belongs to a patient.
- Do not log OTP, patient health information or raw tokens.
- Verify provider callbacks/webhooks cryptographically where applicable.
- Avoid storing unnecessary personal data in booking attempts.

## Tests to write

- Today/tomorrow boundaries in clinic timezone.
- Past date rejected.
- Day-after-tomorrow rejected.
- Closed/blocked slot unavailable.
- 20-minute slot calculation correct.
- One booking per slot under concurrent requests.
- OTP correct/incorrect/expired/too-many-attempts behavior.
- Resend cooldown and rate limits.
- Shared phone numbers do not collide as patient identity.
- Public endpoints accessible without login; internal endpoints remain protected.
- Idempotent retry does not create duplicate booking.
- Audit events and migration behavior.

## Acceptance criteria

- [ ] Availability calculation follows clinic schedule and timezone.
- [ ] Public booking accepts only today/tomorrow.
- [ ] WhatsApp OTP is verified securely.
- [ ] A slot cannot be double-booked under concurrency.
- [ ] Booking creates/links a patient without treating phone as unique.
- [ ] Booking confirmation does not add patient to active queue.
- [ ] Public route security is narrowly configured.
- [ ] Tests are written and docs updated.

## Dependency

Requires Phase 01 auth/security foundation and Phase 02 patient identity. Phase 04 consumes confirmed appointments for check-in and queue ordering.
