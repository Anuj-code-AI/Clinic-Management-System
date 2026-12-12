# Scope and locked decisions

- One doctor initially; fixed 20-minute appointments; one appointment per slot.
- Use `Asia/Kolkata`; online booking only today and tomorrow.
- Website is used for appointment booking. WhatsApp is used for OTP in this flow. Existing doctor-initiated prescription delivery remains separate.
- Online booking: find/create Patient, create Appointment, create linked QueueEntry in `RESERVED`, allocate queue number immediately.
- Walk-in: find/create Patient, create QueueEntry in `WAITING`, `appointment=null`; do not create an Appointment.
- A staff-created scheduled appointment is not a walk-in. `AppointmentSource.STAFF` means staff-created appointment; `QueueSource.WALK_IN` means arrival without an appointment.
- Patient is created/found during successful online booking, not deferred until check-in. Do not overwrite an existing patient's details solely because the phone matches; family members may share a number.
- Queue numbers are patient-facing integers scoped to a date. UUIDs remain internal.
- Both online bookings and walk-ins use the same concurrency-safe daily allocator. Never use `COUNT(*)+1`.
- Counter increment and QueueEntry insert occur in one transaction. Expired/cancelled numbers are not reused; other entries are never renumbered.
- Online reservation deadline is appointment time plus a grace period. Exact duration/configuration must be finalized before Phase 04.
- Out of scope: AppointmentSlot table, BlockedSlot/leave calendar, multiple doctors, variable durations, number reuse/renumbering, WhatsApp booking/reminders.
