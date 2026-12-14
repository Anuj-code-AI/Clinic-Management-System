# 00 — Project Context & AI Handoff

## Product
A single-clinic management system for an Ayurvedic treatment centre. It supports staff/doctor operations, patient records, appointment booking, queue handling, consultations, prescriptions, WhatsApp prescription delivery, and (next) inventory and dispensing.

## What the system does
1. Admin manages internal accounts; there is no public staff registration.
2. Patients are registered/identified and can book appointments through the website.
3. Public booking is verified using WhatsApp OTP.
4. The clinic manages walk-ins and the daily queue.
5. Staff check in booked patients; queue lifecycle rules handle late/no-show reservations.
6. Doctor records consultation and finalizes a structured prescription.
7. Doctor can initiate prescription delivery through WhatsApp after checking patient consent.
8. Inventory and medicine dispensing are planned as the next major domain.

## Architecture
- Java 21 / Spring Boot, PostgreSQL, Flyway, Docker Compose.
- Layered modular monolith; do not split into microservices.
- Domain code is organized under `com.clinic` by feature.
- Typical layers: controller → service → repository → entity/DTO/mapper.
- Controllers handle HTTP only. Services own business rules and transactions. Repositories handle persistence only.
- Flyway owns schema changes; Hibernate uses `ddl-auto: validate`.
- `spring.jpa.open-in-view=false`.
- External calls (Twilio/WhatsApp) must not run inside long database transactions. Use the outbox workflow for reliable asynchronous delivery.
- UUID identifiers are used for core domain records.

## High-level workflow

```mermaid
flowchart TD
    A[Admin creates staff/doctor accounts] --> B[Patient visits website or clinic]
    B --> C{Booking type}
    C -->|Online| D[WhatsApp OTP verification]
    D --> E[Appointment + RESERVED queue entry]
    C -->|Walk-in| F[Staff creates/finds patient]
    F --> G[WAITING queue entry]
    E --> H[Patient arrives]
    G --> I[Doctor queue]
    H --> J[Staff check-in]
    J --> I
    I --> K[Consultation]
    K --> L[Draft prescription]
    L --> M[Finalize prescription]
    M --> N{Consent granted?}
    N -->|Yes| O[Outbox → Twilio WhatsApp PDF]
    N -->|No| P[Do not send]
    M --> Q[Future: dispensing + stock deduction]
```

## Domain relationship sketch

```mermaid
erDiagram
    USER ||--o{ REFRESH_TOKEN : owns
    PATIENT ||--o{ APPOINTMENT : books
    PATIENT ||--o{ QUEUE_ENTRY : visits
    APPOINTMENT o|--o| QUEUE_ENTRY : reserves
    QUEUE_ENTRY ||--o| PRESCRIPTION : receives
    PRESCRIPTION ||--|{ PRESCRIPTION_ITEM : contains
    PRESCRIPTION ||--o{ PRESCRIPTION_DELIVERY_OUTBOX : delivery
    MEDICINE ||--o{ MEDICINE_BATCH : stocked_as
    PRESCRIPTION ||--o{ DISPENSING : fulfilled_by
```

The diagram includes future inventory/dispensing concepts; confirm actual entity mappings before changing code.

## Important decisions (do not casually reverse)
- Single clinic; one doctor in the initial workflow.
- Appointment slots are 20 minutes; one booking per slot.
- Clinic scheduling timezone: `Asia/Kolkata`.
- Booking is website-based; WhatsApp is used for OTP and doctor-initiated prescription delivery only.
- No WhatsApp appointment booking or automatic appointment reminders.
- Booking horizon is today through tomorrow only (subject to current configuration).
- Patient phone number is not unique; family members may share one number.
- Online booking creates an Appointment and a linked `RESERVED` QueueEntry.
- Walk-in creates a `WAITING` QueueEntry without an Appointment.
- Queue number is allocated once and never reused/renumbered.
- Reservation grace period is configurable; current default discussed: 10 minutes.
- Prescription is one per queue entry in the current model; finalized prescription should not be casually edited. Amendment/versioning needs an explicit workflow.
- Dispensing is separate from prescription finalization.
- Prescription WhatsApp delivery requires latest consent `WHATSAPP_PRESCRIPTION_DELIVERY`.
- Twilio delivery uses a PDF URL fetched by Twilio; it must be public HTTPS and signed/expiring.
- Roles are fixed enum values: `ADMIN`, `DOCTOR`, `STAFF`.
- Admin creates internal users; no public signup.
- Audit actor details are snapshots; audit history must survive user deletion.
- Do not edit an already-applied Flyway migration; add a new migration.

## AI / developer operating rules — READ THIS FIRST
**Do not read the entire repository or all files at once.** Work slice-wise:
1. Read this file first.
2. Identify the exact feature/slice being changed.
3. Inspect only the controller, service/interface + implementation, DTOs, entity/enums, repository, relevant migration, security/config and directly called collaborators for that slice.
4. Search for usages of the specific method/type before changing its contract.
5. Do not inspect unrelated modules or dump the whole source tree.
6. Make the smallest coherent change; preserve existing package names, conventions and user work.
7. Before editing, report the files you intend to inspect/change. Do not regenerate working modules.
8. Update the relevant phase/progress documentation after implementation.
9. Never claim compile/tests/migrations passed unless actually executed and evidence exists.
10. For tests, follow `TESTING.md` and implement one service/controller slice at a time.
11. If code conflicts with this document, inspect the relevant source and migrations; actual code + applied database state are authoritative. Report the mismatch instead of silently guessing.
12. Do not read or modify secrets, `.env` values, production data, or unrelated user files.

## Status language
- `PLANNED`: not implemented.
- `IMPLEMENTED`: owner reports/code exists; not independently verified here.
- `VERIFIED`: the relevant command/test was executed successfully and evidence recorded.
- `BLOCKED`: cannot safely proceed due to a missing decision/dependency.

This document is project context, not proof that every described feature is currently production-ready.
