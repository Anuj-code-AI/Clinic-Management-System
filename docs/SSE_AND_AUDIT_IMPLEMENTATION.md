# SSE and Audit Implementation Notes

## What changed

A centralized SSE implementation was added under `com.clinic.notification.sse`.

- `SseController`: authenticated `GET /api/v1/events/stream`.
- `SseConnectionRegistry`: local active emitter registry, role-scoped to DOCTOR and STAFF.
- `ClinicSseService`: creates events, publishes through Redis Pub/Sub, and delivers to local emitters.
- `SseRedisMessageListener` / `SseRedisConfiguration`: fan out events to application instances subscribed to the shared Redis channel.
- `SseAfterCommitPublisher`: schedules publication after the enclosing database transaction commits.
- `SseProperties`: configurable connection timeout, heartbeat and per-role connection cap.

The stream is restricted to DOCTOR and STAFF. ADMIN is intentionally not included. Role is derived from the authenticated principal, never from a query parameter.

## Event triggers added

| Event | Trigger |
|---|---|
| `PATIENT_CREATED` | Patient create succeeds |
| `PATIENT_UPDATED` | Patient update succeeds |
| `PATIENT_ACTIVATED` / `PATIENT_DEACTIVATED` | Patient status changes |
| `WALK_IN_REGISTERED` | Walk-in queue entry is created |
| `QUEUE_ENTRY_CHECKED_IN` | Online reservation is checked in |
| `QUEUE_ENTRY_SKIPPED` / `QUEUE_ENTRY_CANCELLED` | Queue transition succeeds |
| `CONSULTATION_STARTED` / `CONSULTATION_COMPLETED` | Consultation queue transition succeeds |
| `QUEUE_RESERVATION_EXPIRED` | Reservation expiry scheduler expires an entry |
| `PRESCRIPTION_FINALIZED` / `PRESCRIPTION_VOIDED` | Prescription state changes |
| `STOCK_UPDATED` | Stock item is created or stock movement succeeds |

All events are notifications containing only event ID, event type, resource ID and timestamp. They do not contain patient names, phone numbers, diagnoses, prescription contents, OTPs or credentials. The frontend must fetch details through existing authorized REST endpoints.

Every new event is published after commit. If Redis Pub/Sub is temporarily unavailable after the business transaction commits, the business operation remains successful and an error is logged. Clients must resync from REST after initial connection/reconnection. Pub/Sub is not durable.

## Audit coverage

The existing `audit_logs` table and `AuditLogService` were retained; no schema migration was needed for these changes.

- Existing patient audit calls now receive the authenticated actor username instead of recording it as null.
- Existing consent audit calls now receive the authenticated actor username instead of recording it as null.
- Existing queue, walk-in, prescription, stock, admin, authentication, OTP, availability, token and scheduler audit calls remain in place.
- SSE connect and disconnect are recorded as security events with actor, role, IP and action.
- Scheduled system expiry continues to use a null actor ID and the explicit `SYSTEM_QUEUE_EXPIRY` actor username.

Do not put passwords, access/refresh tokens, OTP values, full prescription text, patient phone numbers or unnecessary clinical details into audit `details`. Audit records should describe the action and target, not duplicate sensitive payloads.

## Frontend contract

Connect to `GET /api/v1/events/stream` after authentication. On `RESYNC_REQUIRED`, fetch the authoritative queue/dashboard data. On named events, refresh only the affected data where possible. Deduplicate by event ID and never append a queue item without reconciling server ordering.

The backend uses Spring Security/JWT. Native browser `EventSource` cannot set an arbitrary `Authorization` header. If the frontend only sends access JWTs in that header, use a `fetch()` streaming client or a compatible EventSource implementation that supports the existing auth mechanism. Do not put access tokens in query parameters. If authentication uses an appropriately scoped HttpOnly cookie, configure credentials and CORS deliberately.

## Operational requirements / limitations

- Redis must be reachable by every application instance. The SSE Redis listener uses the same configured Redis connection factory as the application's Redis integration.
- Redis Pub/Sub provides live fan-out, not durable delivery or replay. On connect, the server sends `RESYNC_REQUIRED`; clients fetch current state from REST. If durable replay is required later, implement a transactional outbox/event log and `Last-Event-ID` replay.
- Configure reverse proxies/load balancers not to buffer `text/event-stream` responses and to allow long-lived connections. The response includes `Cache-Control: no-cache, no-transform` and `X-Accel-Buffering: no`.
- The per-role connection limit is local to each application instance, not a global distributed quota.
- The current audit disconnect callback records normal completion, timeout and emitter errors; a hard process crash cannot reliably emit a disconnect audit record.
- SSE is not a substitute for REST authorization, database state, or audit logs.

## Configuration

Defaults in `application.yml`:

```yaml
app:
  sse:
    timeout-ms: 1800000
    heartbeat-interval-ms: 25000
    max-connections-per-role: 100
```

Environment overrides:
- `APP_SSE_TIMEOUT_MS`
- `APP_SSE_HEARTBEAT_INTERVAL_MS`
- `APP_SSE_MAX_CONNECTIONS_PER_ROLE`

## Verification still required

The uploaded archive contains source and resources but no `pom.xml`, Maven wrapper, Dockerfile or complete project root. Therefore this patch has not been compiled or tested here.

Before merging:
1. Compile against the project's exact Spring Boot/Spring Data Redis versions.
2. Add unit tests for emitter cleanup, connection caps, event recipient isolation and after-commit behaviour.
3. Add integration tests using Redis and PostgreSQL for cross-instance fan-out and transaction rollback.
4. Verify the JWT authentication path from the actual frontend client.
5. Verify reverse-proxy buffering and idle timeout configuration.
6. Verify audit rows for patient, consent, queue, prescription, stock, SSE connect/disconnect and scheduler operations.
