package com.clinic.service;

import com.clinic.appointment.model.entity.Appointment;
import com.clinic.appointment.model.enums.AppointmentSource;
import com.clinic.appointment.model.enums.AppointmentStatus;
import com.clinic.appointment.repository.AppointmentRepository;
import com.clinic.audit.service.AuditLogService;
import com.clinic.booking.config.BookingProperties;
import com.clinic.booking.dto.request.BookingRequest;
import com.clinic.booking.dto.response.BookingResponse;
import com.clinic.booking.service.AppointmentBookingServiceImpl;
import com.clinic.common.time.TimeProvider;
import com.clinic.dto.request.WalkInRequest;
import com.clinic.dto.response.QueueEntryResponse;
import com.clinic.dto.response.WalkInResponse;
import com.clinic.exception.exceptions.ResourceConflictException;
import com.clinic.model.entity.DoctorAvailability;
import com.clinic.model.entity.Patient;
import com.clinic.model.entity.QueueEntry;
import com.clinic.model.enums.Gender;
import com.clinic.model.enums.QueueSource;
import com.clinic.model.enums.QueueStatus;
import com.clinic.model.enums.Role;
import com.clinic.notification.sse.SseAfterCommitPublisher;
import com.clinic.otp.service.OtpService;
import com.clinic.repository.DailyQueueNumberAllocator;
import com.clinic.repository.DoctorAvailabilityRepository;
import com.clinic.repository.PatientRepository;
import com.clinic.repository.QueueEntryRepository;
import com.clinic.security.CustomUserDetails;
import com.clinic.util.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class QueueTokenWorkflowTest {

    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Kolkata");

    @Test
    void onlineBookingCreatesReservedEntryWithNoToken() {
        TimeProvider timeProvider = new TimeProvider(
                Clock.fixed(Instant.parse("2026-12-17T03:30:00Z"), CLINIC_ZONE)
        );
        BookingProperties bookingProperties = new BookingProperties("Asia/Kolkata", 30, 20);

        AppointmentRepository appointmentRepository = mock(AppointmentRepository.class);
        DoctorAvailabilityRepository availabilityRepository = mock(DoctorAvailabilityRepository.class);
        PatientRepository patientRepository = mock(PatientRepository.class);
        QueueEntryRepository queueEntryRepository = mock(QueueEntryRepository.class);
        DailyQueueNumberAllocator queueNumberAllocator = mock(DailyQueueNumberAllocator.class);
        OtpService otpService = mock(OtpService.class);
        AuditLogService auditLogService = mock(AuditLogService.class);

        AppointmentBookingServiceImpl service = new AppointmentBookingServiceImpl(
                appointmentRepository,
                availabilityRepository,
                patientRepository,
                queueEntryRepository,
                queueNumberAllocator,
                otpService,
                bookingProperties,
                auditLogService,
                timeProvider
        );

        LocalDate bookingDate = LocalDate.of(2026, 12, 17);
        LocalTime slotStart = LocalTime.of(10, 20);
        DoctorAvailability availability = DoctorAvailability.create(
                DayOfWeek.THURSDAY,
                LocalTime.of(9, 0),
                LocalTime.of(17, 0),
                20
        );

        when(availabilityRepository.findByDayOfWeekAndActiveTrue(DayOfWeek.THURSDAY))
                .thenReturn(List.of(availability));
        when(appointmentRepository.existsActiveByDateAndStartTime(bookingDate, slotStart))
                .thenReturn(false);
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> {
            Patient p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", UUID.randomUUID());
            return p;
        });
        when(appointmentRepository.saveAndFlush(any(Appointment.class))).thenAnswer(inv -> {
            Appointment a = inv.getArgument(0);
            ReflectionTestUtils.setField(a, "id", UUID.randomUUID());
            return a;
        });
        when(queueEntryRepository.saveAndFlush(any(QueueEntry.class))).thenAnswer(inv -> {
            QueueEntry q = inv.getArgument(0);
            ReflectionTestUtils.setField(q, "id", UUID.randomUUID());
            return q;
        });

        BookingRequest request = new BookingRequest(
                "Patient Five",
                "9876543210",
                null,
                null,
                Gender.FEMALE,
                null,
                bookingDate,
                slotStart,
                UUID.randomUUID()
        );

        BookingResponse response = service.bookAppointment(request, "127.0.0.1");

        assertNull(response.queueNumber());
        assertEquals(QueueStatus.RESERVED, response.queueStatus());
        verifyNoInteractions(queueNumberAllocator);
    }

    @Test
    void walkInGetsNextDailyTokenImmediately() {
        TimeProvider timeProvider = new TimeProvider(
                Clock.fixed(Instant.parse("2026-12-17T04:00:00Z"), CLINIC_ZONE)
        );
        LocalDate today = timeProvider.today();

        PatientRepository patientRepository = mock(PatientRepository.class);
        QueueEntryRepository queueEntryRepository = mock(QueueEntryRepository.class);
        DailyQueueCounterService dailyQueueCounterService = mock(DailyQueueCounterService.class);
        AuditLogService auditLogService = mock(AuditLogService.class);
        ClientIpResolver clientIpResolver = mock(ClientIpResolver.class);
        SseAfterCommitPublisher ssePublisher = mock(SseAfterCommitPublisher.class);

        WalkInServiceImpl walkInService = new WalkInServiceImpl(
                timeProvider,
                patientRepository,
                queueEntryRepository,
                dailyQueueCounterService,
                auditLogService,
                clientIpResolver,
                ssePublisher
        );

        CustomUserDetails staff = staffPrincipal();
        HttpServletRequest httpRequest = mock(HttpServletRequest.class);
        when(clientIpResolver.resolveClientIp(httpRequest)).thenReturn("127.0.0.1");
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> {
            Patient p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", UUID.randomUUID());
            return p;
        });
        when(dailyQueueCounterService.allocateNextNumber(today, staff, httpRequest)).thenReturn(1);
        when(queueEntryRepository.save(any(QueueEntry.class))).thenAnswer(inv -> {
            QueueEntry q = inv.getArgument(0);
            ReflectionTestUtils.setField(q, "id", UUID.randomUUID());
            return q;
        });

        WalkInRequest request = new WalkInRequest(
                null,
                "Walk In One",
                "9876500001",
                null,
                null,
                Gender.MALE,
                null
        );

        WalkInResponse response = walkInService.registerWalkIn(request, staff, httpRequest);

        assertEquals(1, response.queueNumber());
        assertEquals(QueueStatus.WAITING, response.status());
        assertEquals(QueueSource.WALK_IN, response.source());
    }

    @Test
    void checkInAssignsNextTokenAndTransitionsReservedToWaiting() {
        Instant checkInInstant = Instant.parse("2026-12-17T04:30:00Z"); // 10:00 IST
        TimeProvider timeProvider = new TimeProvider(Clock.fixed(checkInInstant, CLINIC_ZONE));

        QueueEntryRepository queueEntryRepository = mock(QueueEntryRepository.class);
        DailyQueueNumberAllocator queueNumberAllocator = mock(DailyQueueNumberAllocator.class);
        ClientIpResolver clientIpResolver = mock(ClientIpResolver.class);
        when(clientIpResolver.resolveClientIp(any())).thenReturn("127.0.0.1");

        QueueServiceImpl queueService = new QueueServiceImpl(
                timeProvider,
                queueEntryRepository,
                mock(AuditLogService.class),
                clientIpResolver,
                mock(SseAfterCommitPublisher.class),
                queueNumberAllocator
        );

        LocalDate today = timeProvider.today();
        QueueEntry reserved = createReservedEntry(today, LocalTime.of(10, 20), "CLN-003");
        when(queueEntryRepository.findByIdForUpdate(reserved.getId())).thenReturn(Optional.of(reserved));
        when(queueNumberAllocator.allocateNextNumber(today)).thenReturn(3);

        QueueEntryResponse response = queueService.checkIn(reserved.getId(), staffPrincipal(), mock(HttpServletRequest.class));

        assertEquals(3, response.queueNumber());
        assertEquals(QueueStatus.WAITING, response.status());
        assertEquals(checkInInstant, response.checkedInAt());
        assertEquals(LocalTime.of(10, 20), response.appointmentStartTime());
        assertEquals("CLN-003", response.bookingReference());
        assertEquals(AppointmentStatus.CHECKED_IN, reserved.getAppointment().getStatus());
    }

    @Test
    void lateCheckInOnSameAppointmentDateGetsNextTokenWithoutRenumbering() {
        // Patient booked 09:00 IST, arrives late at 11:30 IST after 4 earlier tokens were allocated.
        Instant lateArrival = Instant.parse("2026-12-17T06:00:00Z");
        TimeProvider timeProvider = new TimeProvider(Clock.fixed(lateArrival, CLINIC_ZONE));

        QueueEntryRepository queueEntryRepository = mock(QueueEntryRepository.class);
        DailyQueueNumberAllocator queueNumberAllocator = mock(DailyQueueNumberAllocator.class);
        ClientIpResolver clientIpResolver = mock(ClientIpResolver.class);
        when(clientIpResolver.resolveClientIp(any())).thenReturn("127.0.0.1");

        QueueServiceImpl queueService = new QueueServiceImpl(
                timeProvider,
                queueEntryRepository,
                mock(AuditLogService.class),
                clientIpResolver,
                mock(SseAfterCommitPublisher.class),
                queueNumberAllocator
        );

        LocalDate today = timeProvider.today();
        QueueEntry lateReservation = createReservedEntry(today, LocalTime.of(9, 0), "CLN-LATE");
        when(queueEntryRepository.findByIdForUpdate(lateReservation.getId()))
                .thenReturn(Optional.of(lateReservation));
        when(queueNumberAllocator.allocateNextNumber(today)).thenReturn(5);

        QueueEntryResponse response = queueService.checkIn(
                lateReservation.getId(),
                staffPrincipal(),
                mock(HttpServletRequest.class)
        );

        assertEquals(5, response.queueNumber());
        assertEquals(QueueStatus.WAITING, response.status());
        verify(queueNumberAllocator).allocateNextNumber(today);
    }

    @Test
    void repeatedCheckInDoesNotAllocateAnotherToken() {
        TimeProvider timeProvider = new TimeProvider(
                Clock.fixed(Instant.parse("2026-12-17T05:00:00Z"), CLINIC_ZONE)
        );
        QueueEntryRepository queueEntryRepository = mock(QueueEntryRepository.class);
        DailyQueueNumberAllocator queueNumberAllocator = mock(DailyQueueNumberAllocator.class);

        QueueServiceImpl queueService = new QueueServiceImpl(
                timeProvider,
                queueEntryRepository,
                mock(AuditLogService.class),
                mock(ClientIpResolver.class),
                mock(SseAfterCommitPublisher.class),
                queueNumberAllocator
        );

        QueueEntry alreadyCheckedIn = createReservedEntry(timeProvider.today(), LocalTime.of(10, 0), "CLN-DUP");
        alreadyCheckedIn.checkIn(3, Instant.parse("2026-12-17T04:45:00Z"));
        when(queueEntryRepository.findByIdForUpdate(alreadyCheckedIn.getId()))
                .thenReturn(Optional.of(alreadyCheckedIn));

        assertThrows(
                ResourceConflictException.class,
                () -> queueService.checkIn(alreadyCheckedIn.getId(), staffPrincipal(), mock(HttpServletRequest.class))
        );
        assertEquals(3, alreadyCheckedIn.getQueueNumber());
        verifyNoInteractions(queueNumberAllocator);
    }

    @Test
    void simultaneousArrivalsReceiveDistinctSequentialTokens() throws Exception {
        TimeProvider timeProvider = new TimeProvider(
                Clock.fixed(Instant.parse("2026-12-17T04:30:00Z"), CLINIC_ZONE)
        );
        LocalDate today = timeProvider.today();
        AtomicInteger sharedCounter = new AtomicInteger(0);

        DailyQueueNumberAllocator atomicAllocator = mock(DailyQueueNumberAllocator.class);
        when(atomicAllocator.allocateNextNumber(today)).thenAnswer(inv -> sharedCounter.incrementAndGet());

        DailyQueueCounterService atomicCounterService = mock(DailyQueueCounterService.class);
        when(atomicCounterService.allocateNextNumber(eq(today), any(), any()))
                .thenAnswer(inv -> sharedCounter.incrementAndGet());

        QueueEntryRepository queueEntryRepository = mock(QueueEntryRepository.class);
        when(queueEntryRepository.save(any(QueueEntry.class))).thenAnswer(inv -> {
            QueueEntry q = inv.getArgument(0);
            ReflectionTestUtils.setField(q, "id", UUID.randomUUID());
            return q;
        });

        PatientRepository patientRepository = mock(PatientRepository.class);
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> {
            Patient p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", UUID.randomUUID());
            return p;
        });

        ClientIpResolver clientIpResolver = mock(ClientIpResolver.class);
        when(clientIpResolver.resolveClientIp(any())).thenReturn("127.0.0.1");

        QueueServiceImpl queueService = new QueueServiceImpl(
                timeProvider,
                queueEntryRepository,
                mock(AuditLogService.class),
                clientIpResolver,
                mock(SseAfterCommitPublisher.class),
                atomicAllocator
        );
        WalkInServiceImpl walkInService = new WalkInServiceImpl(
                timeProvider,
                patientRepository,
                queueEntryRepository,
                atomicCounterService,
                mock(AuditLogService.class),
                clientIpResolver,
                mock(SseAfterCommitPublisher.class)
        );

        int totalArrivals = 8;
        List<Callable<Integer>> tasks = new ArrayList<>();
        CustomUserDetails staff = staffPrincipal();
        HttpServletRequest httpRequest = mock(HttpServletRequest.class);

        for (int i = 0; i < totalArrivals; i++) {
            if (i % 2 == 0) {
                QueueEntry reserved = createReservedEntry(today, LocalTime.of(10, 0).plusMinutes(i * 10L), "CLN-" + i);
                when(queueEntryRepository.findByIdForUpdate(reserved.getId())).thenReturn(Optional.of(reserved));
                tasks.add(() -> queueService.checkIn(reserved.getId(), staff, httpRequest).queueNumber());
            } else {
                WalkInRequest walkInRequest = new WalkInRequest(
                        null, "WalkIn " + i, "98765000" + i, null, null, Gender.MALE, null
                );
                tasks.add(() -> walkInService.registerWalkIn(walkInRequest, staff, httpRequest).queueNumber());
            }
        }

        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            List<Future<Integer>> futures = pool.invokeAll(tasks);
            Set<Integer> assignedTokens = Collections.synchronizedSet(new HashSet<>());
            for (Future<Integer> future : futures) {
                Integer token = future.get();
                assertNotNull(token);
                assertTrue(assignedTokens.add(token), "Duplicate token allocated: " + token);
            }
            assertEquals(totalArrivals, assignedTokens.size());
            assertEquals(totalArrivals, sharedCounter.get());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void reservedAppointmentsAreExcludedFromNumberedWaitingQueue() {
        TimeProvider timeProvider = new TimeProvider(
                Clock.fixed(Instant.parse("2026-12-17T04:30:00Z"), CLINIC_ZONE)
        );
        LocalDate today = timeProvider.today();

        QueueEntryRepository queueEntryRepository = mock(QueueEntryRepository.class);
        QueueServiceImpl queueService = new QueueServiceImpl(
                timeProvider,
                queueEntryRepository,
                mock(AuditLogService.class),
                mock(ClientIpResolver.class),
                mock(SseAfterCommitPublisher.class),
                mock(DailyQueueNumberAllocator.class)
        );

        Patient walkInPatient = Patient.create("Walk In", "9876500002", null, null, null, null);
        ReflectionTestUtils.setField(walkInPatient, "id", UUID.randomUUID());
        QueueEntry waitingWalkIn = QueueEntry.createWalkIn(walkInPatient, today, 1);
        ReflectionTestUtils.setField(waitingWalkIn, "id", UUID.randomUUID());

        QueueEntry reserved = createReservedEntry(today, LocalTime.of(10, 40), "CLN-RES");
        assertNull(reserved.getQueueNumber());

        PageRequest pageable = PageRequest.of(0, 50);
        when(queueEntryRepository.searchQueue(today, QueueStatus.WAITING, null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(waitingWalkIn), pageable, 1));

        Page<QueueEntryResponse> waitingQueue = queueService.getQueue(today, QueueStatus.WAITING, null, null, pageable);

        assertEquals(1, waitingQueue.getTotalElements());
        assertEquals(1, waitingQueue.getContent().get(0).queueNumber());
        assertTrue(waitingQueue.getContent().stream().noneMatch(item -> item.status() == QueueStatus.RESERVED));
    }

    private QueueEntry createReservedEntry(LocalDate date, LocalTime startTime, String bookingRef) {
        Patient patient = Patient.create("Online Patient", "9876543210", null, null, null, null);
        ReflectionTestUtils.setField(patient, "id", UUID.randomUUID());

        Appointment appointment = Appointment.create(
                patient,
                date,
                startTime,
                startTime.plusMinutes(20),
                AppointmentSource.ONLINE,
                bookingRef
        );
        ReflectionTestUtils.setField(appointment, "id", UUID.randomUUID());

        QueueEntry entry = QueueEntry.createOnlineReservation(patient, appointment, date);
        ReflectionTestUtils.setField(entry, "id", UUID.randomUUID());
        return entry;
    }

    private CustomUserDetails staffPrincipal() {
        return new CustomUserDetails(
                UUID.randomUUID(),
                "staff@clinic.local",
                "encoded",
                Role.STAFF,
                true
        );
    }
}
