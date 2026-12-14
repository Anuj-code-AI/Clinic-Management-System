# 03 — Consultation & Prescription Domain

## Goal
Allow the doctor to document a consultation and create a structured prescription associated with a patient visit/QueueEntry.

## Prescription model
- Prescription is associated with a QueueEntry, Patient and prescribing doctor.
- One prescription per QueueEntry in the current design (unique relationship).
- Capture patient and doctor snapshots so the rendered prescription remains historically understandable.
- Prescription contains diagnosis, notes, follow-up date, status and ordered prescription items.
- Each item captures medicine name, dosage, frequency, duration, quantity, instructions and sort order.
- Statuses discussed: `DRAFT`, `FINALIZED`, `VOID`.
- Finalization is a deliberate transition; do not treat a draft as sendable.
- Finalized prescription must not be silently edited. Any amendment/replacement/versioning must be an explicit domain workflow.

## Expected workflow
1. Doctor opens the active patient visit/queue entry.
2. Doctor records consultation details.
3. Doctor creates or updates a DRAFT prescription and its items.
4. Doctor reviews and finalizes it.
5. Finalized prescription becomes eligible for PDF generation and delivery workflow.
6. Dispensing remains a separate workflow and is not implied by finalization.

## Design constraints
- Controller performs HTTP validation and delegates to service.
- Service enforces doctor authorization, queue/patient relationship, lifecycle and item validation.
- Use DTOs; never return JPA entities directly.
- Keep prescription item ordering deterministic.
- Validate positive quantity and sensible non-empty item fields.
- Preserve patient/doctor snapshots.
- Enforce one-prescription-per-queue-entry in the database.
- Audit create/update/finalize/void actions without logging clinical text or prescription contents unnecessarily.

## Known limitations to resolve deliberately
- Versioned amendments/replacement after finalization are not yet established as implemented.
- Entity-level immutability is not equivalent to database-level immutability.
- Confirm whether a finalized/void prescription can be replaced and how delivery history relates to versions.

## Phase 03 acceptance checklist
- [ ] Prescription CRUD is scoped to the correct visit/patient.
- [ ] Only permitted doctor/staff roles can access the relevant operations.
- [ ] Draft/finalize/void transitions are validated.
- [ ] Item validation and ordering are deterministic.
- [ ] Duplicate prescription per QueueEntry is rejected at DB level.
- [ ] Audit events are safe and transactionally correct.
- [ ] Finalized prescription cannot be accidentally mutated through ordinary update APIs.

## Status
The owner has reported the prescription domain code integrated. Treat this as implemented, not independently compile/test verified.
