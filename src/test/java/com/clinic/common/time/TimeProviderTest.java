package com.clinic.common.time;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeProviderTest {

    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Kolkata");

    @Test
    void returnsClinicLocalDateAndTimeFromFixedClock() {
        // 2026-12-17T08:50:00Z == 2026-12-17 14:20:00 Asia/Kolkata
        Instant fixedInstant = Instant.parse("2026-12-17T08:50:00Z");
        TimeProvider timeProvider = new TimeProvider(Clock.fixed(fixedInstant, CLINIC_ZONE));

        assertEquals(fixedInstant, timeProvider.now());
        assertEquals(LocalDate.of(2026, 12, 17), timeProvider.today());
        assertEquals(LocalTime.of(14, 20), timeProvider.currentTime());
        assertEquals(CLINIC_ZONE, timeProvider.zoneId());
        assertEquals(OffsetDateTime.of(2026, 12, 17, 8, 50, 0, 0, ZoneOffset.UTC),
                timeProvider.nowUtcOffsetDateTime());
    }

    @Test
    void clockCanBeReplacedWithDifferentFixedInstants() {
        TimeProvider morning = new TimeProvider(
                Clock.fixed(Instant.parse("2026-12-17T04:50:00Z"), CLINIC_ZONE)
        );
        TimeProvider afternoon = new TimeProvider(
                Clock.fixed(Instant.parse("2026-12-17T08:50:00Z"), CLINIC_ZONE)
        );

        assertEquals(LocalTime.of(10, 20), morning.currentTime());
        assertEquals(LocalTime.of(14, 20), afternoon.currentTime());
    }

    @Test
    void convertsClinicLocalAppointmentTimeToCorrectInstant() {
        TimeProvider timeProvider = new TimeProvider(
                Clock.fixed(Instant.parse("2026-12-17T00:00:00Z"), CLINIC_ZONE)
        );

        Instant instant = timeProvider.toClinicInstant(
                LocalDate.of(2026, 12, 17),
                LocalTime.of(14, 20)
        );

        assertEquals(Instant.parse("2026-12-17T08:50:00Z"), instant);
    }

    @Test
    void interpretsUtcDatabaseTimestampInClinicTimezone() {
        TimeProvider timeProvider = new TimeProvider(
                Clock.fixed(Instant.parse("2026-12-17T00:00:00Z"), CLINIC_ZONE)
        );

        ZonedDateTime clinicTime = timeProvider.toClinicZonedDateTime(
                Instant.parse("2026-12-17T08:50:00Z")
        );

        assertEquals(LocalDate.of(2026, 12, 17), clinicTime.toLocalDate());
        assertEquals(LocalTime.of(14, 20), clinicTime.toLocalTime());
        assertEquals(CLINIC_ZONE, clinicTime.getZone());
    }

    @Test
    void handlesMidnightAndNextDayBoundaryInClinicTimezone() {
        // 2026-12-17T18:45:00Z == 2026-12-18 00:15:00 Asia/Kolkata
        Instant utcLateEvening = Instant.parse("2026-12-17T18:45:00Z");
        TimeProvider timeProvider = new TimeProvider(Clock.fixed(utcLateEvening, CLINIC_ZONE));

        assertEquals(LocalDate.of(2026, 12, 18), timeProvider.today());
        assertEquals(LocalTime.of(0, 15), timeProvider.currentTime());

        // 2026-12-18 00:00:00 IST == 2026-12-17T18:30:00Z
        assertEquals(
                Instant.parse("2026-12-17T18:30:00Z"),
                timeProvider.toClinicInstant(LocalDate.of(2026, 12, 18), LocalTime.MIDNIGHT)
        );
    }
}
