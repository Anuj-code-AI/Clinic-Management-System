# Test Generation & Implementation Instructions for AI

## Non-negotiable workflow: slice-wise only
The `src/test` tree is currently reported by the owner as empty. Do not generate a huge test suite by scanning the whole project.

For each task:
1. Ask which single service/controller slice is being tested, or choose the smallest next untested service if asked to proceed autonomously.
2. Inspect only the target class and its direct dependencies:
   - service interface and implementation;
   - relevant entity/enums and domain methods;
   - repository method signatures;
   - request/response DTOs and validation;
   - controller/security configuration only for controller/API tests;
   - relevant Flyway migration only when DB constraints matter;
   - existing build/test dependencies and nearby test conventions.
3. Search usages of the target methods only when needed. Do not read all source files.
4. Create tests under the matching `src/test/java` package. Do not put tests in production source.
5. Implement one slice, summarize files created and coverage, then stop for review before moving to the next slice unless explicitly told to continue.
6. Do not modify production code just to make a test pass without explaining the defect and proposed fix.
7. Never claim tests pass unless the command was actually run and the output confirms success.

## Required test categories for each applicable method

### Happy path
- Valid input produces the expected result.
- Correct repository calls and state transitions occur.
- Correct response/status is returned.
- Transactional side effects are performed exactly once.

### Null / missing / blank inputs
- Null request/body where applicable.
- Missing required fields.
- Blank strings and whitespace-only strings.
- Null nested objects or collections.
- Empty collections.
- Optional fields absent versus explicitly null.

### Boundary and edge cases
- Minimum/maximum lengths and numeric boundaries.
- Zero and negative quantities/durations where invalid.
- Date/time boundaries, timezone and daylight-saving assumptions where relevant.
- Expired, future, duplicate and stale records.
- Empty result sets.
- Unknown enum values / unsupported state transitions.
- Concurrent requests and race conditions where correctness depends on locking/unique constraints.
- Duplicate retries and idempotency.

### Failure paths
- Repository returns empty / throws.
- External provider timeout, rejection or malformed response.
- Database constraint violation.
- Invalid/expired signature or token.
- Authorization failure and cross-patient/cross-queue access.
- Partial failure between database commit and external side effect.
- Retry exhaustion and stale outbox claim recovery.

### Security/privacy
- Unauthorized role cannot call the operation.
- User cannot access another patient's records by changing an ID.
- Secrets, OTPs, tokens, cookies and clinical details are not returned or logged.
- Public endpoints reject abusive or invalid requests according to rate-limit policy.

## Test types and tool choices
- Unit tests: JUnit 5 + Mockito for service business rules.
- MVC tests: `@WebMvcTest` / MockMvc for validation, status codes, serialization and security boundaries.
- Persistence/integration tests: `@DataJpaTest` or `@SpringBootTest` with PostgreSQL/Testcontainers where DB-specific locking, partial indexes, constraints or Flyway behaviour matter.
- Do not mock the database when verifying PostgreSQL-specific concurrency or migration behaviour.
- Use deterministic Clock/time where expiry and date boundaries are tested.
- Avoid brittle tests tied to private implementation details.

## Domain-specific minimum cases

### Authentication / refresh tokens
- Valid login; invalid credentials; inactive user.
- Refresh success; expired/revoked token; replay of rotated token.
- Concurrent refresh attempts; only one rotation succeeds.
- Logout clears cookie and revokes token.
- Deactivated user cannot refresh or access protected APIs.

### Patient / consent
- Shared phone across multiple patients is allowed.
- Latest consent wins; withdrawn consent blocks prescription delivery.
- Patient access is scoped by role and authorization.

### Booking / queue
- OTP valid, expired, wrong, over-attempted and resent during cooldown.
- Slot available, past, outside working hours, already booked.
- Two concurrent bookings for one slot: only one succeeds.
- Walk-in creates WAITING entry with no Appointment.
- Online booking creates linked RESERVED entry.
- Queue number unique per date, never reused.
- Check-in versus expiry race has one winner.

### Prescription
- Draft creation/update; finalize; void.
- Cannot send/render draft or void prescription.
- Invalid item fields and quantity rejected.
- One prescription per QueueEntry enforced.
- Finalized prescription cannot be silently edited.

### PDF / WhatsApp / outbox
- PDF contains expected sections and is generated only for finalized prescription.
- Invalid/expired HMAC URL rejected; valid URL succeeds.
- Missing/withdrawn consent prevents enqueue.
- Duplicate active send request prevented.
- Worker claims due jobs; stale PROCESSING job recovery works.
- Twilio failure updates retry/failure state correctly.
- Webhook valid signature accepted; invalid signature rejected.
- Delivered/undelivered callback idempotency.
- Twilio accepted but process crashes before SID persistence: document and test chosen recovery semantics.

### Inventory / dispensing (when implemented)
- Receipt increases batch stock.
- Dispensing reduces correct batch quantities using FEFO.
- Expired batch is not dispensed.
- Partial dispensing is handled correctly if supported.
- No negative stock under concurrent dispensing.
- Reversal creates compensating ledger entries; never erase history.

## Naming and organization
- Mirror production package names below `src/test/java`.
- Name tests `<ClassName>Test`; integration tests `<ClassName>IT` if build configuration supports it.
- Use descriptive test names: `finalize_rejectsPrescriptionWithoutItems`.
- Group related cases with nested test classes only when it improves readability.
- Keep fixtures/builders local to the relevant test package unless genuinely shared.

## Completion report format
For every slice report:
- Target class/method.
- Files inspected (short list).
- Test files created/updated.
- Happy/null/edge/failure/security cases covered.
- Tests executed? Exact command and result, or `NOT RUN`.
- Known gaps and next smallest slice.
