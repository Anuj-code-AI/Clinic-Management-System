# 04 — Prescription PDF & WhatsApp Delivery

## Goal
Generate a PDF for a finalized prescription and deliver it only when the doctor explicitly requests delivery and the patient has granted the required consent.

## PDF generation
- Generate PDF on demand from the finalized prescription.
- Include patient/doctor snapshot, diagnosis, medicine items, notes and follow-up details.
- PDF must not be generated for a DRAFT or invalid/void prescription.
- The PDF endpoint uses a signed, expiring URL so Twilio can fetch the document.
- The public URL must be HTTPS and reachable by Twilio.
- HMAC signing secret must come from environment/secret management, be sufficiently random and never be committed.
- Current discussed link lifetime: 48 hours (configurable).
- PDFBox built-in Helvetica is not sufficient for Hindi/Devanagari; embed a suitable Unicode font before supporting those characters.

## Doctor-initiated delivery workflow
1. Doctor invokes the prescription send endpoint.
2. Service verifies prescription is FINALIZED.
3. Service checks the latest `WHATSAPP_PRESCRIPTION_DELIVERY` consent state.
4. If consent is absent/withdrawn, reject delivery.
5. Normalize/validate patient phone.
6. Enqueue an outbox record; do not call Twilio inside the business transaction.
7. Worker claims due jobs and sends the signed PDF URL through the existing WhatsApp/Twilio gateway.
8. Persist Twilio message SID and initial submission result.
9. Twilio status callback updates terminal delivery state (`DELIVERED`, `UNDELIVERED`).
10. Delivery-status API exposes safe status metadata only.

## Reliability and security
- Reuse the existing Twilio WhatsApp gateway and outbox infrastructure; do not create a second sender stack.
- Outbox worker must safely claim jobs, including recovery of stale `PROCESSING` jobs.
- Callback handling must validate `X-Twilio-Signature` in production.
- Build signature-validation URL exactly as Twilio sees the callback URL, including scheme, host and path behind proxies/ngrok.
- Webhook updates must be idempotent; ignore non-terminal/unrecognized states.
- Never log Twilio auth token, signed URL unnecessarily, PDF content, patient clinical data or raw secrets.
- Outbox delivery is at-least-once. A crash after Twilio accepts a message but before SID persistence can cause duplicate delivery; document and mitigate before high-reliability production use.
- Public PDF links are bearer links until expiry; consider revocation/one-time access in hardening.
- Do not claim delivery merely because Twilio accepted the send request; distinguish submitted from delivered.

## Expected API operations (confirm exact paths from controllers)
- Doctor requests WhatsApp delivery for a prescription.
- Doctor/staff checks delivery status.
- Twilio calls the status webhook.
- Twilio fetches the signed public PDF URL.

## Phase 04 acceptance checklist
- [ ] Only finalized prescriptions can be rendered/sent.
- [ ] Latest consent is checked at request time.
- [ ] Duplicate active delivery requests are prevented.
- [ ] Outbox worker claims/retries safely.
- [ ] Twilio media message includes a valid public HTTPS PDF URL.
- [ ] Twilio callback signature is validated.
- [ ] Delivery status transitions are idempotent and correct.
- [ ] Signed URL expiry and secret management are configured.
- [ ] Hindi/Unicode font support is implemented if required by clinic content.
- [ ] Failure and duplicate-send recovery behaviour is documented.

## Status
The owner has reported Phase 04 code integration in progress. Imports, SDK wiring and runtime behaviour still require actual build/integration verification; do not mark this phase verified without evidence.
