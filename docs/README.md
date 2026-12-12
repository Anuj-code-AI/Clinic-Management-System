# Clinic Management Backend — Implementation Handoff

This folder is the working implementation roadmap and handoff. Read the files in order. The roadmap has **six functional implementation phases**, following the completed foundation.

## Read order

1. `00_plan.md` — foundation completed / verification status and project context.
2. `01_plan_auth_admin_users.md` — authentication, admin, user lifecycle and audit.
3. `02_plan_doctor_patients.md` — doctor workflows, patient records and history.
4. `03_plan_public_booking.md` — public appointment booking and WhatsApp OTP.
5. `04_plan_staff_queue.md` — staff workflows, walk-ins, check-in and queue.
6. `05_plan_prescriptions_whatsapp.md` — consultation prescriptions, consent and WhatsApp delivery.
7. `06_plan_inventory_dispensing.md` — medicines, batches, stock transactions and dispensing.
8. `ARCHITECTURE.md`, `DATABASE_DESIGN.md`, `API_CONVENTIONS.md`, `SECURITY.md`, `AUDIT_LOGGING.md`, `DECISIONS.md`, `PROGRESS.md`.

## Rules for the next developer or AI

- Read every plan and reference document before changing code.
- Inspect the actual repository, `pom.xml`, application configuration, migrations and `git status` first.
- Preserve existing owner work and uncommitted changes.
- Work sequentially. Do not begin a later phase while its dependencies are unstable.
- Implement one bounded slice at a time. Write tests, but do not spend time running them unless the owner explicitly asks. Record tests as `TESTS_WRITTEN`, not `COMPLETED`.
- Do not claim build, migration, runtime or test success without actual evidence.
- Do not edit an applied Flyway migration. Add a new versioned migration.
- When code and docs disagree, inspect the repository, report the mismatch and ask before irreversible product/schema changes.
- Update `PROGRESS.md`, `DECISIONS.md` and the relevant phase plan after each slice.
- Keep the system a layered modular monolith. Do not introduce microservices.
