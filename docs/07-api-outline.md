# API outline

Planning inventory; define DTOs, validation and exact response contracts during implementation.

## Phase 01
- GET `/api/v1/doctor/working-hours` — authorized doctor/staff.
- PUT `/api/v1/doctor/working-hours` — authorized doctor/staff.
- GET `/api/v1/booking/availability?date=YYYY-MM-DD` — public.

## Phase 02
- POST `/api/v1/queue/walk-in` — authorized staff/doctor.
- GET `/api/v1/queue/today` — authorized staff/doctor.
- GET `/api/v1/queue/{id}` — authorized staff/doctor.

## Phase 03
- POST `/api/v1/booking/otp/send` — public, rate-limited.
- POST `/api/v1/booking/otp/verify` — public, rate-limited.
- POST `/api/v1/booking` — public, rate-limited.

## Phase 04
- GET `/api/v1/queue/reservations/today` — authorized staff/doctor.
- POST `/api/v1/queue/{id}/check-in` — authorized staff/doctor.

Use DTOs, never expose JPA entities directly. Validate inputs, use consistent errors, enforce authorization, rate-limit public endpoints, and never accept a client-provided queue number.
