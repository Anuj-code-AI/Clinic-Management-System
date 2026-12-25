package com.clinic.booking.service;

import com.clinic.appointment.model.entity.Appointment;
import com.clinic.appointment.model.enums.AppointmentSource;
import com.clinic.appointment.model.enums.AppointmentStatus;
import com.clinic.appointment.repository.AppointmentRepository;
import com.clinic.booking.config.BookingProperties;
import com.clinic.booking.dto.request.BookingRequest;
import com.clinic.booking.dto.response.BookingResponse;
import com.clinic.common.time.TimeProvider;
import com.clinic.exception.exceptions.ApiException;
import com.clinic.model.entity.Patient;
import com.clinic.model.entity.QueueEntry;
import com.clinic.model.entity.DoctorAvailability;
import com.clinic.otp.service.OtpService;
import com.clinic.repository.DoctorAvailabilityRepository;
import com.clinic.repository.DailyQueueNumberAllocator;
import com.clinic.repository.PatientRepository;
import com.clinic.repository.QueueEntryRepository;
import com.clinic.audit.service.AuditLogService;
import com.clinic.util.WhatsAppPhoneNumber;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.hibernate.exception.ConstraintViolationException;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AppointmentBookingServiceImpl
        implements AppointmentBookingService {

    private static final String PUBLIC_ACTOR = "PUBLIC_BOOKING";

    private static final Set<AppointmentStatus> OCCUPYING_STATUSES =
            EnumSet.of(
                    AppointmentStatus.BOOKED,
                    AppointmentStatus.CONFIRMED,
                    AppointmentStatus.CHECKED_IN
            );

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AppointmentRepository appointmentRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final PatientRepository patientRepository;
    private final QueueEntryRepository queueEntryRepository;
    private final DailyQueueNumberAllocator queueNumberAllocator;
    private final OtpService otpService;
    private final BookingProperties bookingProperties;
    private final TimeProvider timeProvider;
    private final AuditLogService auditLogService;

    @Override
    @Transactional
    public BookingResponse bookAppointment(
            BookingRequest request,
            String clientIp
    ) {

        String phone = WhatsAppPhoneNumber.normalize(request.phone());

        // 1. Validate requested date and time.
        validateBookingDate(request.appointmentDate());

        // 2. Verify that the requested slot matches the doctor's schedule.
        LocalTime endTime = validateAndGetSlotEnd(
                request.appointmentDate(),
                request.startTime()
        );

        // 3. Recheck availability inside this transaction.
        boolean alreadyBooked =
                appointmentRepository
                        .existsByAppointmentDateAndStartTimeAndStatusIn(
                                request.appointmentDate(),
                                request.startTime(),
                                OCCUPYING_STATUSES
                        );

        if (alreadyBooked) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "SLOT_UNAVAILABLE",
                    "This appointment slot is no longer available."
            );
        }

        try {
            // 4. Consume verified OTP.
            // This joins the current transaction. If booking fails,
            // OTP consumption rolls back as well.
            otpService.consumeVerifiedChallenge(
                    request.otpChallengeId(),
                    phone
            );

            // 5. Create a new patient record.
            Patient patient = Patient.create(
                    request.fullName().trim(),
                    phone,
                    normalizeOptional(request.email()),
                    request.dateOfBirth(),
                    request.gender(),
                    normalizeOptional(request.address())
            );

            patient = patientRepository.save(patient);

            // 6. Create appointment.
            String bookingReference = generateBookingReference();

            Appointment appointment = Appointment.create(
                    patient,
                    request.appointmentDate(),
                    request.startTime(),
                    endTime,
                    AppointmentSource.ONLINE,
                    bookingReference
            );

            appointment = appointmentRepository.saveAndFlush(appointment);

            // 7. Allocate queue number atomically.
            // This SQL operation participates in the same transaction.
            Integer queueNumber = queueNumberAllocator.allocateNextNumber(
                    request.appointmentDate()
            );

            // 8. Create reserved queue entry.
            QueueEntry queueEntry = QueueEntry.createOnlineReservation(
                    patient,
                    appointment,
                    request.appointmentDate(),
                    queueNumber
            );

            queueEntry = queueEntryRepository.saveAndFlush(queueEntry);

            // 9. Audit successful public booking.
            auditLogService.recordBusinessEvent(
                    null,
                    PUBLIC_ACTOR,
                    "ONLINE_APPOINTMENT_BOOKED",
                    "APPOINTMENT",
                    appointment.getId().toString(),
                    clientIp,
                    "Booking reference: " + bookingReference
                            + "; queue number: " + queueNumber
            );

            return new BookingResponse(
                    appointment.getId(),
                    bookingReference,
                    appointment.getAppointmentDate(),
                    appointment.getStartTime(),
                    appointment.getEndTime(),
                    appointment.getStatus(),
                    queueEntry.getId(),
                    queueEntry.getQueueNumber(),
                    queueEntry.getStatus(),
                    timeProvider.zoneId().getId()
            );

        } catch (DataIntegrityViolationException ex) {

            if (isActiveAppointmentSlotConflict(ex)) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "SLOT_UNAVAILABLE",
                        "This appointment slot was just booked. Please choose another slot."
                );
            }

            throw ex;
        }
    }

    private void validateBookingDate(LocalDate date) {

        LocalDate today = timeProvider.today();

        LocalDate maximumDate = today.plusDays(
                bookingProperties.advanceBookingDays()
        );

        if (date.isBefore(today) || date.isAfter(maximumDate)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_BOOKING_DATE",
                    "Appointment date is outside the allowed booking window."
            );
        }
    }

    private boolean isActiveAppointmentSlotConflict(Throwable exception) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof ConstraintViolationException violation) {

                return "uk_appointments_active_slot".equals(
                        violation.getConstraintName()
                );
            }

            current = current.getCause();
        }

        return false;
    }

    private LocalTime validateAndGetSlotEnd(
            LocalDate date,
            LocalTime startTime
    ) {

        LocalDate today = timeProvider.today();
        LocalTime now = timeProvider.currentTime();

        if (date.equals(today) && !startTime.isAfter(now)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "SLOT_ALREADY_STARTED",
                    "This appointment slot has already started."
            );
        }

        int duration = bookingProperties.slotDurationMinutes();

        LocalTime endTime = startTime.plusMinutes(duration);

        List<DoctorAvailability> periods =
                availabilityRepository
                        .findAllByDayOfWeekAndActiveTrueOrderByStartTimeAsc(
                                date.getDayOfWeek()
                        );

        boolean validSlot = periods.stream().anyMatch(period -> {

            LocalTime periodStart = period.getStartTime();
            LocalTime periodEnd = period.getEndTime();

            if (startTime.isBefore(periodStart)
                    || endTime.isAfter(periodEnd)) {
                return false;
            }

            long minutesFromPeriodStart =
                    java.time.Duration.between(periodStart, startTime).toMinutes();

            return minutesFromPeriodStart % duration == 0
                    && startTime.getSecond() == 0
                    && startTime.getNano() == 0;
        });

        if (!validSlot) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_APPOINTMENT_SLOT",
                    "The requested time is not a valid appointment slot."
            );
        }

        return endTime;
    }

    private String generateBookingReference() {

        // 12 random bytes = 96 bits of randomness.
        byte[] bytes = new byte[12];
        SECURE_RANDOM.nextBytes(bytes);

        StringBuilder reference = new StringBuilder("CLN-");

        for (byte value : bytes) {
            reference.append(
                    String.format("%02X", value & 0xFF)
            );
        }

        return reference.toString();
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }
}
