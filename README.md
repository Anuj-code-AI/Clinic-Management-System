# Clinic Management Backend

A production-grade RESTful backend service for clinic operations, built with **Java 21** and **Spring Boot**. Handles appointment slot scheduling, patient visit history, doctor dashboards, medicine inventory tracking, staff portals, and automated prescription delivery via Twilio WhatsApp webhooks.

---

## Tech Stack

* **Language & Framework:** Java 21, Spring Boot (Spring MVC, Spring Data JPA, Spring Security)
* **Authentication & Security:** JWT (JJWT), Role-Based Access Control (RBAC)
* **Database & Migrations:** PostgreSQL, Flyway
* **Mapping & Boilerplate:** MapStruct, Lombok
* **Integrations:** Twilio WhatsApp API (Webhooks & Messaging)
* **API Documentation:** Springdoc OpenAPI (Swagger UI)
* **Containerization & Testing:** Docker, Docker Compose, Testcontainers

---

## Core Features

* **Role-Based Access Control:** Separate access scopes for Doctors, Staff, and Administrators secured via stateless JWT authentication.
* **Appointment & Slot Scheduling:** Automated slot generation, conflict validation, and status lifecycle management.
* **Patient & Visit Management:** Tracks patient records, clinical visit notes, diagnoses, and audit logs.
* **Medicine Inventory:** Monitors stock levels, batch tracking, and low-stock thresholds.
* **WhatsApp Prescription Delivery:** Asynchronous webhook processing to dispatch digital prescriptions and track message delivery statuses via Twilio.

---

## Project Structure

```text
clinic-management-backend/
├── src/
│   ├── main/
│   │   ├── java/com/clinic/...
│   │   │   ├── config/          # Security, JWT, OpenAPI, and async configs
│   │   │   ├── controller/      # REST API endpoints
│   │   │   ├── dto/             # Request/response payloads & MapStruct mappers
│   │   │   ├── entity/          # JPA entities & audit models
│   │   │   ├── exception/       # Global exception handlers & custom errors
│   │   │   ├── repository/      # Spring Data JPA repositories
│   │   │   └── service/         # Core business logic & webhook processors
│   │   └── resources/
│   │       ├── db/migration/    # Versioned Flyway SQL migration scripts
│   │       └── application.yml  # Application & profile configuration
│   └── test/                    # Unit & Testcontainers integration tests
├── docker-compose.yml           # PostgreSQL & local service orchestration
└── pom.xml                      # Maven dependencies and build plugins