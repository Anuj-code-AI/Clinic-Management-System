package com.clinic.booking.service;

import com.clinic.appointment.model.entity.Appointment;
import com.clinic.appointment.repository.AppointmentRepository;
import com.clinic.booking.config.BookingProperties;
import com.clinic.booking.dto.request.BookingRequest;
import com.clinic.booking.dto.response.BookingResponse;
import com.clinic.common.time.TimeProvider;
import com.clinic.model.entity.DoctorAvailability;
import com.clinic.model.entity.Patient;
import com.clinic.model.entity.QueueEntry;
import com.clinic.model.enums.Gender;
import com.clinic.otp.service.OtpService;
import com.clinic.repository.DailyQueueNumberAllocator;
import com.clinic.repository.DoctorAvailabilityRepository;
import com.clinic.repository.PatientRepository;
import com.clinic.repository.QueueEntryRepository;
import com.clinic.audit.service.AuditLogService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AppointmentBookingTimeTest {

    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Kolkata");

    @Test
    void appointmentDateAndStartTimeRemainClinicLocalWithoutUtcShift() {
        // 2026-12-17 14:18:00 IST (08:48:00Z), booking 14:20:00 IST slot
        TimeProvider timeProvider = new TimeProvider(
                Clock.fixed(Instant.parse("2026-12-17T08:48:00Z"), CLINIC_ZONE)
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
                timeProvider,
                auditLogService
        );

        LocalDate appointmentDate = LocalDate.of(2026, 12, 17);
        LocalTime startTime = LocalTime.of(14, 20);

        when(availabilityRepository.findAllByDayOfWeekAndActiveTrueOrderByStartTimeAsc(DayOfWeek.THURSDAY))
                .thenReturn(List.of(DoctorAvailability.create(
                        DayOfWeek.THURSDAY,
                        LocalTime.of(9, 0),
                        LocalTime.of(17, 0)
                )));
        when(appointmentRepository.existsByAppointmentDateAndStartTimeAndStatusIn(any(), any(), any()))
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
        when(queueNumberAllocator.allocateNextNumber(appointmentDate)).thenReturn(1);
        when(queueEntryRepository.saveAndFlush(any(QueueEntry.class))).thenAnswer(inv -> {
            QueueEntry q = inv.getArgument(0);
            ReflectionTestUtils.setField(q, "id", UUID.randomUUID());
            return q;
        });

        BookingRequest request = new BookingRequest(
                "Asha Rao",
                "+919876543210",
                null,
                LocalDate.of(1992, 5, 10),
                Gender.FEMALE,
                null,
                appointmentDate,
                startTime,
                UUID.randomUUID()
        );

        BookingResponse response = service.bookAppointment(request, "127.0.0.1");

        ArgumentCaptor<Appointment> appointmentCaptor = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentRepository).saveAndFlush(appointmentCaptor.capture());

        Appointment saved = appointmentCaptor.getValue();
        assertEquals(LocalDate.of(2026, 12, 17), saved.getAppointmentDate());
        assertEquals(LocalTime.of(14, 20), saved.getStartTime());
        assertEquals(LocalTime.of(14, 40), saved.getEndTime());

        assertEquals(LocalDate.of(2026, 12, 17), response.appointmentDate());
        assertEquals(LocalTime.of(14, 20), response.startTime());
        assertEquals(LocalTime.of(14, 40), response.endTime());
        assertEquals("Asia/Kolkata", response.timezone());
    }

    @Test
    void allowsNextDayBookingNearUtcMidnightBoundary() {
        // 2026-12-17T18:45:00Z == 2026-12-18 00:15:00 IST
        TimeProvider timeProvider = new TimeProvider(
                Clock.fixed(Instant.parse("2026-12-17T18:45:00Z"), CLINIC_ZONE)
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
                timeProvider,
                auditLogService
        );

        LocalDate clinicToday = LocalDate.of(2026, 12, 18);
        LocalTime morningSlot = LocalTime.of(10, 20);

        when(availabilityRepository.findAllByDayOfWeekAndActiveTrueOrderByStartTimeAsc(DayOfWeek.FRIDAY))
                .thenReturn(List.of(DoctorAvailability.create(
                        DayOfWeek.FRIDAY,
                        LocalTime.of(9, 0),
                        LocalTime.of(17, 0)
                )));
        when(appointmentRepository.existsByAppointmentDateAndStartTimeAndStatusIn(any(), any(), any()))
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
        when(queueNumberAllocator.allocateNextNumber(clinicToday)).thenReturn(1);
        when(queueEntryRepository.saveAndFlush(any(QueueEntry.class))).thenAnswer(inv -> {
            QueueEntry q = inv.getArgument(0);
            ReflectionTestUtils.setField(q, "id", UUID.randomUUID());
            return q;
        });

        BookingRequest request = new BookingRequest(
                "Vikram Mehta",
                "+919876543211",
                null,
                null,
                null,
                null,
                clinicToday,
                morningSlot,
                UUID.randomUUID()
        );

        BookingResponse response = service.bookAppointment(request, "127.0.0.1");

        assertEquals(clinicToday, response.appointmentDate());
        assertEquals(LocalTime.of(10, 20), response.startTime());
    }
}
