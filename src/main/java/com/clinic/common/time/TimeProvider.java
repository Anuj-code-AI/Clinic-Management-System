package com.clinic.common.time;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Objects;

/**
 * Centralized provider for current instants and clinic-local dates and times.
 * <p>
 * All business services should inject {@code TimeProvider} instead of calling
 * {@code Instant.now()}, {@code LocalDate.now()}, {@code LocalTime.now()}, or
 * {@code ZoneId.systemDefault()} directly.
 */
@Component
public class TimeProvider {

    private final Clock clock;

    public TimeProvider(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public Instant now() {
        return clock.instant();
    }

    public OffsetDateTime nowOffsetDateTime() {
        return OffsetDateTime.now(clock);
    }

    public OffsetDateTime nowUtcOffsetDateTime() {
        return OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    public LocalTime currentTime() {
        return LocalTime.now(clock);
    }

    public ZoneId zoneId() {
        return clock.getZone();
    }

    public Clock clock() {
        return clock;
    }

    /**
     * Converts a clinic-local date and wall-clock time to an absolute {@link Instant}
     * using the configured clinic timezone.
     */
    public Instant toClinicInstant(LocalDate date, LocalTime time) {
        Objects.requireNonNull(date, "date must not be null");
        Objects.requireNonNull(time, "time must not be null");
        return ZonedDateTime.of(date, time, clock.getZone()).toInstant();
    }

    /**
     * Converts an absolute {@link Instant} to a {@link ZonedDateTime} in the clinic timezone.
     */
    public ZonedDateTime toClinicZonedDateTime(Instant instant) {
        Objects.requireNonNull(instant, "instant must not be null");
        return ZonedDateTime.ofInstant(instant, clock.getZone());
    }
}
