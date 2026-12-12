# 06 — Progress Ledger and Open Questions

## Status vocabulary

Use only:

- `NOT_STARTED`
- `IN_PROGRESS`
- `IMPLEMENTED` — source code exists, but is not necessarily verified.
- `TESTS_WRITTEN` — tests exist, but may not have been executed.
- `DOCUMENTED`
- `COMPLETED` — acceptance criteria passed and evidence is recorded.
- `BLOCKED`

Never mark a phase `COMPLETED` because code was generated or because an AI assistant says it is done.

## Current status snapshot

This snapshot reflects the latest discussion, not a fresh repository inspection.

| Area | Current status | Notes |
|---|---|---|
| Foundation / Phase 00 | `IMPLEMENTED` / verification unknown | Earlier docs say authored but Docker build, Flyway startup and health checks were not verified. Recheck repository/runtime. |
| Role enum refactor | `IMPLEMENTED` in current design | Enum `ADMIN`, `DOCTOR`, `STAFF`; old role entity/seeder/join table are superseded. Verify migrations and source. |
| User entity | `IMPLEMENTED` in current design | UUID, username, email, password hash, enum role, active flag and timestamps. No `mustChangePassword` in latest model. |
| Refresh token entity | `IMPLEMENTED` in current design | Protected no-args constructor; use static factory from service packages. Verify implementation. |
| Login/JWT | `IMPLEMENTED` in current design | Verify current class implementations, security matcher and real login flow. |
| Refresh rotation/logout | `IMPLEMENTED` in recent design discussion; runtime verification unknown | Verify controller, service, row lock, cookie clearing and replay handling. |
| Admin create/list/status | `IMPLEMENTED` in current design | Actor context passed to service; create/activate/deactivate/list audit actions required. |
| Audit logging | `IN_PROGRESS` | Verify transaction semantics, failed-login recording, coverage and audit read authorization. |
| Password change/reset/first-login lifecycle | `NOT_STARTED` / design required | Latest User entity does not contain `mustChangePassword`. Decide and implement deliberately. |
| Login rate limiting/lockout | `NOT_STARTED` | Required before production. |
| CSRF or strict Origin defense for cookie endpoints | `NOT_STARTED` / verify | Do not deploy cookie-based refresh/logout with CSRF disabled and no alternative defense. |
| CORS allow-list | `NOT_STARTED` / verify | Explicit production frontend origins required. |
| Patient management | `NOT_STARTED` | Next phase; see `05_NEXT_PHASE_PATIENTS.md`. |
| Docker/Flyway/health smoke verification | `NOT_STARTED` / evidence missing | Owner/developer must run and record actual result. |
| Automated security/integration tests | `NOT_STARTED` / evidence missing | Do not claim tests pass without output. |

## Immediate handoff checklist

The next developer/AI should do these steps in order:

1. Inspect the repository tree and read `pom.xml`, all application configuration files, all Flyway migrations and current source for auth/admin/audit.
2. Check `git status` and preserve uncommitted owner work.
3. Compare actual code with `01_CURRENT_IMPLEMENTATION.md`; report mismatches before changing code.
4. Inspect `flyway_schema_history` in the actual PostgreSQL database. Determine whether old role tables were ever applied.
5. Compile the project and report exact errors. Do not silently rewrite unrelated code.
6. Verify `AdminService`, `AdminServiceImpl` and `AdminUserController` signatures match:
   - create receives request + actor UUID + actor username + IP;
   - list receives actor UUID + actor username + IP;
   - status update receives target UUID + new status + actor UUID + actor username + IP.
7. Verify `AuditLogService` transaction semantics. Successful business events should share the business transaction; failed login attempts may use a separate transaction.
8. Verify `RefreshToken.create(...)` exists and service code no longer invokes the protected constructor from another package.
9. Verify refresh rotation uses a database row lock and hashes raw tokens before persistence.
10. Verify CSRF/Origin protection, CORS, cookie attributes, token revocation on user deactivation and password lifecycle gaps.
11. Update this ledger with evidence and then start the patient phase only after the foundation/auth layer is stable.

## Open decisions requiring owner input

- What exact patient fields does the clinic collect at intake?
- Which consent purposes must be recorded, and how is consent obtained?
- What is the approved role matrix for patient read/create/update?
- What is the chosen first-login password-change and password-reset flow?
- What is the chosen CSRF defense for refresh/logout cookie endpoints?
- Is the existing Flyway V1 applied to any persistent environment, and what is its exact schema?
- Which frontend origins must be allowed in production?

## Evidence log template

For every verification, record date, command/environment, result and relevant output location. Example:

| Check | Command/environment | Result | Evidence |
|---|---|---|---|
| Maven compile | `mvn -DskipTests compile` | NOT RUN | — |
| Docker image build | project Docker build | NOT RUN | — |
| Flyway migration | clean PostgreSQL database | NOT RUN | — |
| Application health | local/container health endpoint | NOT RUN | — |
| Auth integration tests | test profile + PostgreSQL | NOT RUN | — |
