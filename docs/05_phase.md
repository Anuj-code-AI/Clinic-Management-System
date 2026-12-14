# 05 — Remaining Work: Inventory, Security Hardening & Production Readiness

This phase is the remaining work register. Do not assume all items must be implemented in one giant change. Break work into small, reviewable slices.

## A. Inventory and dispensing domain
- Medicine catalogue and medicine identifiers.
- Batch-aware stock with expiry dates.
- Stock receipt, adjustment, write-off and audit trail.
- FEFO (first-expiry-first-out) allocation.
- Dispensing linked to a finalized prescription, but separate from prescription finalization.
- Partial dispensing support if clinic workflow requires it.
- No negative stock; enforce transactionally and with appropriate DB constraints.
- Reconcile stock ledger and batch balances; never update stock silently.
- Define returns/cancellations and reversal entries before production.

## B. Authentication and application security
- Login rate limiting and sensible lockout/abuse controls.
- Refresh/logout CSRF defence or strict Origin/Referer validation; SameSite alone is not sufficient.
- Explicit CORS allow-list; no wildcard origin with credentials.
- Review JWT lifetime, signing-key rotation and active-user/role reload.
- Confirm access-token revocation strategy after deactivation/logout.
- Password change/reset lifecycle and temporary credential handling.
- Strong password policy and secure password storage.
- Ensure all endpoints have explicit role authorization.
- Restrict Swagger/OpenAPI and actuator endpoints in production.
- Validate Twilio webhook signatures.
- Protect patient records, prescriptions and PDFs with least-privilege access.
- Review IDOR risks for patient, queue, prescription and delivery-status identifiers.
- Apply request size limits and safe validation/error handling.

## C. Rate limiting and abuse prevention
- Rate-limit login, OTP send, OTP verify, public booking and any public lookup.
- Use distributed/shared storage (e.g. Redis or database-backed counters) if multiple app instances may run; in-memory limits alone are not sufficient for horizontal deployment.
- Apply limits by a combination of IP, normalized phone/account and operation.
- Add OTP resend cooldown, maximum attempts, expiry and temporary lockout.
- Avoid revealing whether a phone number or patient record exists.
- Return consistent retry guidance without exposing internal counters.
- Ensure webhook endpoints are signature-validated rather than treated as ordinary public APIs.

## D. Operational reliability
- Production HTTPS and reverse-proxy configuration.
- Correct forwarded-header handling for generated URLs and Twilio signature validation.
- Environment/secret-manager configuration; rotate credentials and signing secrets.
- Database backup schedule and tested restore procedure.
- Migration clean-install and upgrade-path verification.
- Health/readiness endpoints and useful but non-sensitive logs.
- Monitoring/alerting for failed outbox jobs, delivery backlog, DB failures and application health.
- Outbox retry/backoff, poison-message handling and manual replay procedures.
- Review scheduled-job concurrency if multiple instances are deployed.
- Docker image hardening, non-root runtime, resource limits and deployment configuration.
- Retention policy for audit logs, PDFs and patient data.
- Privacy review and clinic operational sign-off.

## E. Quality gates
- Complete slice-wise unit and integration test coverage per `TESTING.md`.
- Compile/package with the production profile.
- Run Flyway against a clean database and a representative upgrade database.
- Verify Hibernate `validate`.
- Test auth, role boundaries, CSRF/Origin, CORS and rate limits.
- Test queue and stock concurrency using PostgreSQL, not only mocks.
- Test Twilio webhook signature and delivery failure paths.
- Record command, environment, date and result. `IMPLEMENTED` is not `VERIFIED`.

## Recommended implementation order
1. Finish and verify current Phase 04 wiring.
2. Close critical auth/browser security gaps (CSRF/Origin, CORS, login/OTP limits).
3. Add inventory and dispensing with ledger-based stock integrity.
4. Add automated tests slice-wise.
5. Complete deployment, backups, monitoring, restore drill and production security review.
