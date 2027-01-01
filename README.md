# Clinic Management System

A full-stack clinic management application with a **Java 21 and Spring Boot backend**, designed to streamline clinic operations including appointment booking, patient management, consultation records, medicine inventory, dispensing, and prescription delivery.

The system provides dedicated Admin, Doctor, and Staff portals, with secure authentication, role-based authorization, and a public appointment booking workflow with WhatsApp OTP verification.

## Live Deployment

- **Application:** [https://clinic.campushive.online](https://clinic.campushive.online)
- **Backend Repository:** [Add repository URL]
- **API Documentation:** Available when enabled in the application configuration.

> The application is deployed for demonstration and testing. It is not presented as a live clinical production system.

---

## Tech Stack

| Category | Technologies |
|---|---|
| Language | Java 21 |
| Backend | Spring Boot, Spring MVC |
| Security | Spring Security, JWT, RBAC |
| Database | PostgreSQL |
| Database Migrations | Flyway |
| Caching & Rate Limiting | Redis |
| Persistence | Spring Data JPA, Hibernate |
| Object Mapping | MapStruct |
| Boilerplate Reduction | Lombok |
| Messaging Integration | Twilio WhatsApp API |
| API Documentation | Springdoc OpenAPI |
| Containerization | Docker, Docker Compose |
| Testing | JUnit, Testcontainers |
| Deployment | Render, Cloudflare |
| Build Tool | Maven |

---

## Core Features

### 1. Authentication and Authorization
- Stateless authentication using JWT access tokens.
- Refresh-token-based session renewal.
- Role-based access control for Admin, Doctor, and Staff.
- Secure login, logout, and token refresh workflows.
- No public registration; user accounts are managed by administrators.
- Protected dashboard routes and backend APIs.

### 2. Appointment Booking and Scheduling
- Public appointment booking workflow.
- Available-slot retrieval and conflict validation.
- WhatsApp OTP verification before booking confirmation.
- Appointment lifecycle and status management.
- Slot allocation designed to prevent conflicting bookings.
- Support for doctor-managed appointment and walk-in workflows.

### 3. Patient Management
- Patient registration and profile management.
- Patient history and consultation records.
- Clinical notes and diagnosis management.
- Consent and audit-related records.

### 4. Medicine Inventory and Dispensing
- Medicine stock management.
- Batch and inventory tracking.
- Stock availability validation.
- Separate medicine dispensing workflow.
- Inventory updates associated with dispensing operations.

### 5. Prescription Management
- Digital prescription generation.
- Prescription PDF generation.
- Doctor-initiated prescription delivery through WhatsApp.
- Twilio messaging integration.
- Webhook handling for message delivery status updates.

### 6. Queue Management
- Appointment and walk-in queue workflows.
- Queue token management.
- Daily queue tracking and allocation.
- Support for operational queue updates.

### 7. Rate Limiting and Security
- Redis-backed distributed sliding-window rate limiting.
- Endpoint-specific request limits.
- Public authentication and booking endpoint protection.
- Cloudflare proxy, HTTPS, managed WAF rules, bot protection, and rate limiting.

### 8. Dashboard Interfaces
- Admin dashboard for system administration and user management.
- Doctor dashboard for patient and consultation workflows.
- Staff dashboard for operational workflows.
- Public landing page and appointment booking interface.

---

## Architecture Overview

The application follows a modular Spring Boot backend architecture.

```text
                    Internet
                       |
                   Cloudflare
                       |
                 Render Web Service
                       |
                Spring Boot Backend
                       |
       +---------------+----------------+
       |               |                |
 Authentication    Business Logic    Rate Limiting
       |               |                |
       |         +-----+------+         |
       |         |     |      |         |
       |      Booking Patient Inventory |
       |         |     |      |         |
       |         +-----+------+         |
       |               |                |
       +---------------+----------------+
                       |
             +---------+---------+
             |                   |
         PostgreSQL            Redis
             |
        Flyway Migrations

                       |
                Twilio WhatsApp
```

### Architectural Considerations

- Modular separation of business domains.
- Database schema versioning through Flyway.
- Stateless authentication and authorization.
- Redis-backed request throttling.
- Transaction-aware business operations.
- External messaging integration through Twilio.
- Containerized local development environment.

---

## Project Structure

```text
clinic-management-backend/
├── src/
│   ├── main/
│   │   ├── java/com/clinic/
│   │   │   ├── config/
│   │   │   ├── common/
│   │   │   ├── auth/
│   │   │   ├── user/
│   │   │   ├── patient/
│   │   │   ├── appointment/
│   │   │   ├── booking/
│   │   │   ├── otp/
│   │   │   ├── queue/
│   │   │   ├── consultation/
│   │   │   ├── prescription/
│   │   │   ├── inventory/
│   │   │   ├── dispensing/
│   │   │   ├── notification/
│   │   │   ├── outbox/
│   │   │   └── system/
│   │   └── resources/
│   │       ├── db/migration/
│   │       ├── templates/
│   │       ├── static/
│   │       └── application.yml
│   └── test/
├── docs/
├── docker-compose.yml
├── Dockerfile
└── pom.xml
```

---

## Local Development

### Prerequisites

- Java 21
- Maven
- Docker and Docker Compose
- PostgreSQL (or Docker-managed PostgreSQL)
- Redis

### Run with Docker Compose

```bash
git clone <repository-url>
cd clinic-management-backend

docker compose up --build
```

### Run with Maven

```bash
./mvnw spring-boot:run
```

Configure the required environment variables before starting the application.

---

## Environment Configuration

The application uses environment-based configuration for sensitive credentials and deployment-specific settings.

Typical configuration includes:

```properties
SPRING_PROFILES_ACTIVE=prod

DB_URL=<database-url>
DB_USERNAME=<database-username>
DB_PASSWORD=<database-password>

REDIS_URL=<redis-url>

JWT_SECRET=<secure-secret>

APP_TRUST_FORWARDED_HEADERS=<configured-value>
APP_TRUSTED_PROXIES=<configured-proxies>

TWILIO_ACCOUNT_SID=<account-sid>
TWILIO_AUTH_TOKEN=<auth-token>
TWILIO_WHATSAPP_NUMBER=<whatsapp-number>
```

Never commit production credentials, JWT secrets, database passwords, or messaging API tokens to source control.

---

## Database Management

- PostgreSQL is used as the primary relational database.
- Flyway manages version-controlled schema migrations.
- Hibernate schema validation is used instead of automatic schema generation.
- Database changes are maintained through migration scripts.

---

## Testing

The project includes a testing structure using:

- JUnit for application and business-logic tests.
- Spring Boot testing support.
- Testcontainers for PostgreSQL integration testing.

---

## Security Notes

- Protected endpoints require authentication and appropriate role authorization.
- Public endpoints have request-rate protections.
- Refresh tokens are handled through secure cookie-based authentication.
- Sensitive configuration is supplied through environment variables.
- HTTPS is enforced through the deployment configuration.

This repository is intended as a software engineering demonstration and should undergo additional security, operational, privacy, and compliance reviews before handling real clinical data.

---

## Author

**Anuj Chourasiya**

Backend Developer | Java | Spring Boot | Distributed Systems

- GitHub: [Anuj-code-AI](https://github.com/Anuj-code-AI)
- LinkedIn: [Anuj Chourasiya](https://www.linkedin.com/in/anujchourasiya)
