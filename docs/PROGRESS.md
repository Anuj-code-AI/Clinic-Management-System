# Progress Ledger

Status values: `NOT_STARTED`, `IN_PROGRESS`, `IMPLEMENTED`, `TESTS_WRITTEN`, `DOCUMENTED`, `COMPLETED`, `BLOCKED`.

Do not mark `COMPLETED` without evidence. Writing tests is not the same as running tests.

| Plan | Scope | Current status snapshot | Verification note |
|---|---|---|---|
| 00 | Foundation | `IMPLEMENTED` (owner-reported) | Build, Docker, Flyway and health verification evidence not recorded here. |
| 01 | Auth/admin/users/audit | `IN_PROGRESS` | Latest code discussed; verify compile, controller/service signatures, audit transaction semantics, refresh rotation, logout and security hardening. |
| 02 | Doctor/patients | `NOT_STARTED` | Await Phase 01 stabilization and clinic-approved patient fields. |
| 03 | Public booking/OTP | `NOT_STARTED` | Depends on patient model and confirmed clinic schedule. |
| 04 | Staff/queue | `NOT_STARTED` | Depends on patient and appointment models; grace-period rules need confirmation. |
| 05 | Prescriptions/WhatsApp | `NOT_STARTED` | Depends on patient and visit/queue context; consent and doctor workflow required. |
| 06 | Inventory/dispensing | `NOT_STARTED` | Depends on prescription item contract for prescription-linked dispensing. |

## Immediate next work

1. Inspect actual repository and compare it with `01_plan_auth_admin_users.md`.
2. Resolve Phase 01 compile and wiring mismatches without regenerating unrelated code.
3. Verify refresh token factory, row-lock rotation and cookie/CSRF-or-Origin protection.
4. Verify audit coverage and transaction behavior.
5. Write the remaining Phase 01 tests. Per owner preference, do not run tests unless asked; accurately record them as written/not run.
6. Only after Phase 01 acceptance criteria are satisfied, begin Phase 02.

## Evidence log

| Check | Result | Evidence |
|---|---|---|
| Maven compile | NOT RECORDED | — |
| Docker build/startup | NOT RECORDED | — |
| Flyway clean migration | NOT RECORDED | — |
| Hibernate validation | NOT RECORDED | — |
| Auth/admin integration tests | NOT RECORDED | — |
