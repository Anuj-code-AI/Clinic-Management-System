package com.clinic.scheduler.service;

import com.clinic.appointment.model.entity.Appointment;
import com.clinic.appointment.model.enums.AppointmentSource;
import com.clinic.appointment.model.enums.AppointmentStatus;
import com.clinic.common.time.TimeProvider;
import com.clinic.model.entity.Patient;
import com.clinic.model.entity.QueueEntry;
import com.clinic.model.enums.QueueStatus;
import com.clinic.notification.sse.SseAfterCommitPublisher;
import com.clinic.repository.QueueEntryRepository;
import com.clinic.audit.service.AuditLogService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class QueueReservationExpiryServiceTest {

    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Kolkata");

    @Test
    void doesNotExpireBeforeAppointmentPlusGracePeriod() {
        // Appointment 14:20 IST + 10 min grace = 14:30 IST (09:00:00Z)
        // Current time: 14:29:59 IST (08:59:59Z) -> not expired
        Instant beforeCutoff = Instant.parse("2026-12-17T08:59:59Z");
        TimeProvider timeProvider = new TimeProvider(Clock.fixed(beforeCutoff, CLINIC_ZONE));

        QueueEntryRepository queueEntryRepository = mock(QueueEntryRepository.class);
        AuditLogService auditLogService = mock(AuditLogService.class);

        QueueReservationExpiryServiceImpl service =
                new QueueReservationExpiryServiceImpl(
                        queueEntryRepository,
                        auditLogService,
                        timeProvider,
                        mock(SseAfterCommitPublisher.class)
                );

        ReflectionTestUtils.setField(service, "gracePeriodMinutes", 10);
        ReflectionTestUtils.setField(service, "batchSize", 100);

        OffsetDateTime expectedNow = OffsetDateTime.ofInstant(beforeCutoff, ZoneOffset.UTC);
        when(queueEntryRepository.findExpiredReservationsForUpdate(
                eq(expectedNow), eq("Asia/Kolkata"), eq(10), eq(100)
        )).thenReturn(List.of());

        int processed = service.expireMissedReservations();

        assertEquals(0, processed);
        verify(queueEntryRepository).findExpiredReservationsForUpdate(
                expectedNow, "Asia/Kolkata", 10, 100
        );
        verifyNoInteractions(auditLogService);
    }

    @Test
    void expiresReservationWhenGracePeriodHasElapsed() {
        // Appointment 14:20 IST + 10 min grace = 14:30 IST (09:00:00Z)
        Instant atCutoff = Instant.parse("2026-12-17T09:00:00Z");
        TimeProvider timeProvider = new TimeProvider(Clock.fixed(atCutoff, CLINIC_ZONE));

        QueueEntryRepository queueEntryRepository = mock(QueueEntryRepository.class);
        AuditLogService auditLogService = mock(AuditLogService.class);

        QueueReservationExpiryServiceImpl service =
                new QueueReservationExpiryServiceImpl(
                        queueEntryRepository,
                        auditLogService,
                        timeProvider,
                        mock(SseAfterCommitPublisher.class)
                );
        ReflectionTestUtils.setField(service, "gracePeriodMinutes", 10);
        ReflectionTestUtils.setField(service, "batchSize", 100);

        Patient patient = Patient.create("Asha Rao", "+919876543210", null, null, null, null);
        Appointment appointment = Appointment.create(
                patient,
                LocalDate.of(2026, 12, 17),
                LocalTime.of(14, 20),
                LocalTime.of(14, 40),
                AppointmentSource.ONLINE,
                "CLN-TEST-001"
        );
        QueueEntry queueEntry = QueueEntry.createOnlineReservation(
                patient,
                appointment,
                LocalDate.of(2026, 12, 17),
                1
        );
        ReflectionTestUtils.setField(queueEntry, "id", UUID.randomUUID());

        OffsetDateTime expectedNow = OffsetDateTime.ofInstant(atCutoff, ZoneOffset.UTC);
        when(queueEntryRepository.findExpiredReservationsForUpdate(
                eq(expectedNow), eq("Asia/Kolkata"), eq(10), eq(100)
        )).thenReturn(List.of(queueEntry));

        int processed = service.expireMissedReservations();

        assertEquals(1, processed);
        assertEquals(QueueStatus.EXPIRED, queueEntry.getStatus());
        assertEquals(AppointmentStatus.NO_SHOW, appointment.getStatus());
        verify(auditLogService).recordBusinessEvent(
                eq(null),
                eq("SYSTEM_QUEUE_EXPIRY"),
                eq("QUEUE_RESERVATION_EXPIRED"),
                eq("QUEUE_ENTRY"),
                eq(queueEntry.getId().toString()),
                eq(null),
                anyString()
        );
    }

    @Test
    void passesUtcInstantAndConfiguredTimezoneToExpiryQuery() {
        Instant fixed = Instant.parse("2026-12-17T18:35:00Z");
        TimeProvider timeProvider = new TimeProvider(Clock.fixed(fixed, CLINIC_ZONE));

        QueueEntryRepository queueEntryRepository = mock(QueueEntryRepository.class);
        AuditLogService auditLogService = mock(AuditLogService.class);

        QueueReservationExpiryServiceImpl service =
                new QueueReservationExpiryServiceImpl(
                        queueEntryRepository,
                        auditLogService,
                        timeProvider,
                        mock(SseAfterCommitPublisher.class)
                );
        ReflectionTestUtils.setField(service, "gracePeriodMinutes", 10);
        ReflectionTestUtils.setField(service, "batchSize", 50);

        when(queueEntryRepository.findExpiredReservationsForUpdate(
                eq(OffsetDateTime.ofInstant(fixed, ZoneOffset.UTC)),
                eq("Asia/Kolkata"),
                anyInt(),
                anyInt()
        )).thenReturn(List.of());

        service.expireMissedReservations();

        verify(queueEntryRepository).findExpiredReservationsForUpdate(
                OffsetDateTime.ofInstant(fixed, ZoneOffset.UTC),
                "Asia/Kolkata",
                10,
                50
        );
    }
}
