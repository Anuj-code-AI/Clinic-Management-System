# Phase 03 — Online booking and WhatsApp OTP

## Provider
Use Twilio Programmable Messaging with WhatsApp and backend-managed OTP (the selected option). Do not switch to Twilio Verify without explicit design review. Sandbox recipients must join the sandbox; production needs suitable sender/template configuration.

## API outline
| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/v1/booking/otp/send` | Public, rate-limited |
| POST | `/api/v1/booking/otp/verify` | Public, rate-limited |
| GET | `/api/v1/booking/availability?date=` | Public |
| POST | `/api/v1/booking` | Public, rate-limited |

## OTP security
- 5-minute expiry; maximum 5 incorrect attempts; 60-second resend cooldown.
- Rate-limit by phone and IP; normalize phone to E.164.
- Store HMAC-based OTP hash, never plaintext or ordinary unsalted SHA-256.
- Supersede prior pending challenge when issuing a new one.
- Consume verified challenge on successful booking.
- Keep Twilio credentials and HMAC secret outside source control.
- OTP demonstrates control of the WhatsApp account, not legal identity.

## Booking flow
1. Patient selects a slot and submits details/WhatsApp number.
2. Backend sends OTP through Twilio; backend verifies it.
3. Booking transaction revalidates date, working hours, slot alignment and availability.
4. Find/create permanent Patient.
5. Allocate queue number using the same allocator as walk-ins.
6. Create Appointment and linked QueueEntry (`ONLINE_APPOINTMENT`, `RESERVED`).
7. Consume verified OTP.
8. Commit appointment, queue entry, counter update and OTP consumption atomically.

Do not call Twilio inside the booking transaction. Handle provider-send failure safely. Enforce active-slot uniqueness in PostgreSQL and return a clear conflict if another booking wins the race. Do not expose OTP/hash in API responses.
