# Architecture

- Layered modular monolith under `com.clinic`; no microservices for the initial clinic release.
- Layers: `controller`, `service`, `service.impl`, `repository`, `model.entity`, `model.enums`, `dto.request`, `dto.response`, `mapper`, `config`, `security`, `exception`, `payload`.
- Controllers handle HTTP concerns only; no repository access or business logic.
- Services own business rules and transaction boundaries.
- Repositories do not make authorization decisions.
- Flyway owns DDL; Hibernate validates.
- External messaging uses adapters/services and outbox patterns. Do not hold a database transaction open while calling WhatsApp/Twilio.
- Frontend subdomains are deployment choices, not authorization controls.
- Suggested domain groupings as modules grow: auth/user/admin/audit, patient/consent, booking/otp/availability, queue/visit, consultation/prescription/delivery/outbox, inventory/dispensing.
