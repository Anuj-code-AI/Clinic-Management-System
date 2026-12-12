# Audit Logging

Audit rows store actor ID/username snapshots, action, entity type/id, IP, safe details and timestamp. Do not FK actor ID to users; audit history must survive user deletion.

## Phase 01 baseline actions
`LOGIN_SUCCESS`, `LOGIN_FAILED`, `REFRESH_TOKEN_ISSUED`, `REFRESH_TOKEN_ROTATED`, `REFRESH_TOKEN_REVOKED`, `USER_CREATED`, `USER_ACTIVATED`, `USER_DEACTIVATED`, `USER_LIST_VIEWED`.

## Later phase actions
- Phase 02: `PATIENT_CREATED`, `PATIENT_UPDATED`, sensitive `PATIENT_VIEWED`.
- Phase 03: booking created/cancelled/rescheduled, OTP outcomes (never OTP value).
- Phase 04: appointment check-in, walk-in added, queue status changes/reorder.
- Phase 05: consultation and prescription lifecycle, consent grant/withdrawal, delivery requested/sent/failed.
- Phase 06: medicine changes, stock receipt/adjustment/write-off, dispensing lifecycle.

Successful business audit writes belong in the same transaction as the business mutation. Failed login attempts may use `REQUIRES_NEW` so the failure is retained. Do not use `REQUIRES_NEW` indiscriminately for success events.

Never audit raw passwords, password hashes, JWTs, refresh tokens/hashes, cookies, OTP values, prescription text, PDF contents or unnecessary patient clinical details. Restrict and paginate audit-log reads.
