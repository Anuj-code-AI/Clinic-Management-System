# Centralized Time Management Architecture

## 1. Overview & Clinic Timezone Policy

The clinic operates in **`Asia/Kolkata`** (IST, UTC+05:30).
All backend and frontend components derive the clinic timezone from a single configuration source:

- **Backend configuration**: `app.booking.timezone: Asia/Kolkata` in `src/main/resources/application.yml`.
- **Database & JVM persistence timezone**: PostgreSQL session timezone and `spring.jpa.properties.hibernate.jdbc.time_zone` remain **`UTC`**.
- **JVM default timezone**: Enforced to **`UTC`** at startup (`ClinicApplication.main` and `TimeConfig.enforceUtcJvmDefaultTimeZone`) so JDBC/Hibernate `TIME` and `DATE` bindings never inherit the host OS timezone (e.g., `Asia/Calcutta` on Windows).

### Root Cause of the Original Appointment Time-Shift Bug

When the Spring Boot application ran on Windows with JVM default timezone `Asia/Calcutta` (`+05:30`) alongside `hibernate.jdbc.time_zone: UTC`, Hibernate's `TimeJdbcType` bound `Appointment.startTime` (`LocalTime`) by calling `java.sql.Time.valueOf(localTime)` (which interpreted `LocalTime` in `Asia/Calcutta`) and passing a `UTC` `Calendar` to `PreparedStatement.setTime(index, time, utcCal)`. This subtracted 5 hours 30 minutes before writing to PostgreSQL's `TIME` column (e.g., `14:20` IST became `08:50`, and `10:20` IST became `04:50`).

Because `QueueEntryRepository.findExpiredReservationsForUpdate` evaluates `(a.appointment_date + a.start_time) AT TIME ZONE :timezone`, PostgreSQL interpreted the shifted `08:50` as `08:50 IST`—already 5.5 hours in the past—causing newly booked online appointments to be marked `EXPIRED` / `NO_SHOW` on the next scheduler run.

Enforcing `TimeZone.setDefault(TimeZone.getTimeZone("UTC"))` ensures `java.sql.Time` and `Calendar(UTC)` agree on UTC, so `LocalTime` values are persisted verbatim without offset shifting.

---

## 2. UTC vs. Clinic-Local Date & Time Rules

| Data | Java Type | Database Type | Semantics |
|---|---|---|---|
| Absolute timestamp (`created_at`, `updated_at`, `expires_at`, JWT `iat`/`exp`) | `Instant` / `OffsetDateTime` | `TIMESTAMPTZ` | Exact moment in time (stored in UTC) |
| Appointment / queue calendar date | `LocalDate` | `DATE` | Clinic-local calendar date (`YYYY-MM-DD`) |
| Appointment / availability wall-clock time | `LocalTime` | `TIME` | Clinic-local wall-clock time (`HH:mm:ss`) |
| Clinic timezone | `ZoneId` | Configuration (`app.booking.timezone`) | `Asia/Kolkata` |

**Rules:**
1. Never convert appointment `LocalDate` or `LocalTime` to UTC.
2. Convert local `(LocalDate, LocalTime)` to an `Instant` **only** when comparing against the current instant (e.g., check-in grace period or reservation expiry), using `timeProvider.toClinicInstant(date, time)` or SQL `AT TIME ZONE :timezone`.
3. Never call `Instant.now()`, `LocalDate.now()`, `LocalTime.now()`, `OffsetDateTime.now()`, or `ZoneId.systemDefault()` in business services.

---

## 3. Backend `TimeProvider` Usage (`com.clinic.common.time`)

- `ClinicTimeProperties`: `@ConfigurationProperties(prefix = "app.booking")` exposing `timezone` and `zoneId()`.
- `TimeConfig`: Enforces JVM default `UTC` timezone and registers the `Clock` bean (`Clock.system(properties.zoneId())`).
- `TimeProvider`: `@Component` wrapping the injected `Clock`.

Inject `TimeProvider` into services and use:
- `timeProvider.now()` -> `Instant`
- `timeProvider.nowUtcOffsetDateTime()` -> `OffsetDateTime` (UTC)
- `timeProvider.today()` -> clinic-local `LocalDate`
- `timeProvider.currentTime()` -> clinic-local `LocalTime`
- `timeProvider.zoneId()` -> configured clinic `ZoneId`
- `timeProvider.toClinicInstant(date, time)` -> `Instant`
- `timeProvider.toClinicZonedDateTime(instant)` -> `ZonedDateTime`

---

## 4. Frontend Time Utility Usage (`window.ClinicTime`)

`src/main/resources/static/js/core/time.js` is loaded before `api-client.js` and page scripts in all HTML templates (`landing-page.html`, `staff.html`, `doctor.html`, `admin.html`).

Available functions on `window.ClinicTime`:
- `getTimeZone()` / `setTimeZone(tz)` — single source of truth for the clinic timezone (defaults to `"Asia/Kolkata"`).
- `getTodayDate()` — returns today's clinic-local date as `YYYY-MM-DD`.
- `isValidLocalDate(isoDate)` — validates `YYYY-MM-DD` calendar dates without `Date`.
- `formatLocalDate(isoDate)` — formats `YYYY-MM-DD` (e.g., `Thu, 17 Dec 2026`) using pure calendar math (never `new Date`).
- `normalizeLocalTime(timeStr)` — normalizes `HH:mm` or `HH:mm:ss` to `HH:mm:ss`.
- `formatLocalTime(timeStr)` — formats `HH:mm:ss` to `hh:mm AM/PM` without `Date`.
- `formatTimestamp(isoTimestamp)` — parses absolute UTC timestamps and formats them in the clinic timezone.

`window.ClinicApi` delegates `getTodayIST`, `formatDateOnly`, `formatDateTimeIST`, and `formatTimeIST` to `window.ClinicTime` for backward compatibility.

---

## 5. Scheduler & Queue Expiry Behavior

- `QueueReservationExpiryScheduler` triggers `QueueReservationExpiryService.expireMissedReservations()` on `app.booking.reservation-expiry.fixed-delay-ms` (default `30000` ms).
- `QueueReservationExpiryServiceImpl` passes `timeProvider.nowUtcOffsetDateTime()` and `timeProvider.zoneId().getId()` (`Asia/Kolkata`) to `QueueEntryRepository.findExpiredReservationsForUpdate`.
- PostgreSQL evaluates `((a.appointment_date + a.start_time) AT TIME ZONE :timezone) + (:graceMinutes * INTERVAL '1 minute') <= :now` with `FOR UPDATE OF qe SKIP LOCKED`, preserving concurrency safety and status consistency (`RESERVED` -> `EXPIRED`, `BOOKED`/`CONFIRMED` -> `NO_SHOW`).

---

## 6. Deterministic Time-Dependent Testing

- Construct `TimeProvider` directly with `Clock.fixed(Instant.parse("..."), ZoneId.of("Asia/Kolkata"))` in unit tests.
- Never rely on the machine's current clock or system timezone.
- Cover midnight/next-day IST boundaries (e.g., `18:30Z` = `00:00 IST` next day) and exact grace-period cutoffs.

---

## 7. Existing Database Records Note

Any `appointments` rows created **prior** to this fix while the JVM ran in `Asia/Calcutta` with `hibernate.jdbc.time_zone: UTC` may have `start_time` and `end_time` stored 5 hours 30 minutes earlier than intended (and may have been prematurely marked `NO_SHOW` with `queue_entries.status = 'EXPIRED'`).

No automatic data migration is included. Inspect affected rows before applying any manual correction:
```sql
SELECT id, appointment_date, start_time, end_time, status, created_at
FROM appointments
WHERE created_at < '<deployment-timestamp>'
ORDER BY created_at DESC;
```
