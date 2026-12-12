# Phase 01 — Working hours and availability

## Data
`DoctorAvailability`: UUID id, `DayOfWeek dayOfWeek`, `LocalTime startTime`, `LocalTime endTime`, active flag, created/updated timestamps. Multiple rows per weekday support split shifts.

## API outline
| Method | Endpoint | Access |
|---|---|---|
| GET | `/api/v1/doctor/working-hours` | Authorized doctor/staff |
| PUT | `/api/v1/doctor/working-hours` | Authorized doctor/staff |
| GET | `/api/v1/booking/availability?date=YYYY-MM-DD` | Public |

## Rules
- Only today or tomorrow in `Asia/Kolkata`.
- Generate consecutive 20-minute slots wholly contained within active working periods.
- Exclude past slots for today and slots occupied by active appointments.
- Reject start >= end, incomplete slot boundaries, and overlapping active periods on the same weekday.
- No separate AppointmentSlot table.
- Availability is informational, not a reservation. Booking revalidates within its transaction.
- PostgreSQL uniqueness protection, not the availability read, prevents double booking.
