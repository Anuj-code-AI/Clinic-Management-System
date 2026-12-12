# 05 — Consultation, Prescriptions, Consent and WhatsApp Delivery

## Goal

Allow the doctor to record a consultation and create a structured prescription, then deliver the finalized prescription through WhatsApp when the patient has given the required consent.

## Confirmed scope decisions

- WhatsApp is limited to doctor-initiated prescription delivery.
- No WhatsApp appointment booking.
- No automatic WhatsApp appointment reminders in the current scope.
- Prescription creation and medicine dispensing are separate actions.
- Prescription items are structured database records.
- A finalized prescription is immutable. Corrections require an amendment/version approach.
- WhatsApp provider acceptance is not the same as delivery; retain provider message identifiers and delivery status callbacks where supported.

## Scope

- Consultation record linked to patient and, where applicable, appointment/queue visit.
- Doctor-only consultation and prescription authoring.
- Structured prescription and prescription items.
- Draft/finalized lifecycle.
- Prescription version/amendment strategy.
- Consent record for prescription delivery via WhatsApp.
- PDF generation from finalized prescription.
- Secure PDF storage and controlled retrieval for provider media delivery.
- Twilio/WhatsApp send integration.
- Outbox/retry mechanism for reliable delivery.
- Provider status callback/webhook handling.
- Prescription delivery history and audit trail.

## Implementation order

1. Confirm consultation fields and minimum clinically required data with the doctor.
2. Define prescription fields and item schema; do not store the entire prescription only as free text.
3. Define draft/finalized/amended state machine and immutability rules.
4. Confirm consent wording, purpose, capture, timestamp, withdrawal and how delivery is blocked after withdrawal.
5. Add consultation, prescription, item, consent and delivery migrations.
6. Implement consultation APIs and doctor-only authorization.
7. Implement prescription draft/update/finalize workflow.
8. Implement amendment/version workflow for finalized prescriptions.
9. Generate a PDF from persisted structured data.
10. Store PDF safely; avoid public permanent URLs. Use short-lived or otherwise controlled provider-accessible media URLs as required.
11. Implement outbox-backed WhatsApp send request and retry policy.
12. Persist provider SID and delivery state; handle callbacks idempotently and validate webhook signatures.
13. Add patient delivery history and audit events.
14. Add tests and update docs.

## Reliability and security requirements

- Do not make the database transaction depend on a synchronous external WhatsApp send.
- Persist the delivery intent/outbox event first, then dispatch asynchronously.
- Retry transient failures with bounded backoff; do not retry permanent failures indefinitely.
- Callback handling must be idempotent.
- Validate Twilio webhook signatures.
- Do not expose patient PDFs through guessable public paths.
- Do not send if required consent is absent or withdrawn.
- Never log prescription content, OTP, raw tokens or sensitive patient data.
- Store provider response metadata safely; distinguish queued/accepted/sent/delivered/failed states according to provider semantics.

## Audit actions

- `CONSULTATION_CREATED` / `CONSULTATION_UPDATED`
- `PRESCRIPTION_CREATED`
- `PRESCRIPTION_FINALIZED`
- `PRESCRIPTION_AMENDED`
- `PRESCRIPTION_DELIVERY_REQUESTED`
- `PRESCRIPTION_DELIVERY_SENT` or provider-state-specific action
- `PRESCRIPTION_DELIVERY_FAILED`
- `WHATSAPP_CONSENT_GRANTED`
- `WHATSAPP_CONSENT_WITHDRAWN`

Keep audit details minimal and never include prescription text or PDF contents.

## Tests to write

- Only authorized doctor can author/finalize prescriptions.
- Prescription item validation and persistence.
- Finalized prescription cannot be edited in place.
- Amendment creates a new version and preserves original.
- Delivery blocked without valid consent.
- Delivery blocked after consent withdrawal.
- PDF generated from persisted prescription data.
- Outbox dispatch/retry behavior.
- Provider callback signature validation and idempotency.
- Provider accepted/sent/delivered statuses are not conflated.
- Audit events and access restrictions.

## Acceptance criteria

- [ ] Consultation and prescription data model approved.
- [ ] Draft/finalize/amend lifecycle enforced.
- [ ] Consent controls WhatsApp prescription delivery.
- [ ] PDF generation/storage is secure.
- [ ] Outbox delivery and callback status tracking work.
- [ ] Delivery history is available to authorized users.
- [ ] Audit and tests are written.
- [ ] API and progress docs updated.

## Dependency

Requires Phase 02 patient identity and Phase 04 visit/queue context. A basic consultation can link to a patient even when an appointment is absent if the clinic approves walk-in consultation behavior.
