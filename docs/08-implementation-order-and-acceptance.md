# Implementation order and acceptance criteria

## Order
1. Review and lock entity fields, enum values, relationships and constraints.
2. Write V3 for the finalized schema.
3. Apply/validate V3 and verify Hibernate `ddl-auto=validate`.
4. Implement working-hours APIs and validation.
5. Implement dynamic slot generation and availability.
6. Implement DailyQueueCounter persistence and concurrency-safe allocator.
7. Implement walk-in registration and basic queue reads.
8. Implement OTP lifecycle and Twilio WhatsApp delivery.
9. Implement online booking transaction and Patient/Appointment/QueueEntry linkage.
10. Implement reservation listing, expected-arrival calculation, check-in and expiry.
11. Write tests. Do not mark tests passed unless they were actually executed successfully.

## Acceptance criteria
- V1/V2 remain unchanged; V3 matches JPA mappings.
- Multiple working periods/day work; overlaps are rejected.
- Only complete 20-minute slots are generated; today/tomorrow uses Asia/Kolkata.
- Past and occupied slots are excluded; booking revalidates transactionally.
- Walk-in creates/finds Patient and a `WAITING` QueueEntry with no Appointment.
- Online booking creates/finds Patient, Appointment and linked `RESERVED` QueueEntry.
- Walk-in and online bookings share one concurrency-safe daily counter.
- Duplicate active appointment slots and duplicate daily queue numbers are prevented by DB constraints.
- OTP limits, expiry, HMAC storage, cooldown and rate limits are enforced.
- On-time check-in preserves queue number; missed reservation expires without number reuse or renumbering.
- Check-in and expiry cannot both win a race.

## Status convention
`NOT STARTED`, `IN PROGRESS`, `IMPLEMENTED`, `VERIFIED`.
Implemented means code exists. Verified means relevant checks were actually executed and passed.
