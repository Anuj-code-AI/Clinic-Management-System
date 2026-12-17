package com.clinic.appointment.service;

import com.clinic.appointment.model.enums.AppointmentStatus;
import com.clinic.appointment.repository.AppointmentRepository;
import com.clinic.booking.config.BookingProperties;
import com.clinic.booking.dto.response.AvailableSlotResponse;
import com.clinic.booking.dto.response.AvailableSlotsResponse;
import com.clinic.common.time.TimeProvider;
import com.clinic.exception.exceptions.ApiException;
import com.clinic.model.entity.DoctorAvailability;
import com.clinic.repository.DoctorAvailabilityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AppointmentAvailabilityServiceImpl
        implements AppointmentAvailabilityService {

    private static final Set<AppointmentStatus> OCCUPYING_STATUSES =
            EnumSet.of(
                    AppointmentStatus.BOOKED,
                    AppointmentStatus.CONFIRMED,
                    AppointmentStatus.CHECKED_IN
            );

    private final AppointmentRepository appointmentRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final BookingProperties bookingProperties;
    private final TimeProvider timeProvider;

    @Override
    public AvailableSlotsResponse getAvailableSlots(LocalDate date) {

        validateBookingDate(date);

        ZoneId clinicZone = timeProvider.zoneId();

        LocalDate today = timeProvider.today();
        LocalTime currentTime = timeProvider.currentTime();

        DayOfWeek dayOfWeek = date.getDayOfWeek();

        List<DoctorAvailability> workingPeriods =
                availabilityRepository
                        .findAllByDayOfWeekAndActiveTrueOrderByStartTimeAsc(
                                dayOfWeek
                        );

        List<LocalTime> occupiedStartTimes =
                appointmentRepository.findOccupiedStartTimes(
                        date,
                        OCCUPYING_STATUSES
                );

        List<AvailableSlotResponse> slots = workingPeriods.stream()
                .flatMap(period -> generateSlots(
                        period,
                        date,
                        today,
                        currentTime,
                        occupiedStartTimes
                ).stream())
                .toList();

        return new AvailableSlotsResponse(
                date,
                clinicZone.getId(),
                bookingProperties.slotDurationMinutes(),
                slots
        );
    }

    private List<AvailableSlotResponse> generateSlots(
            DoctorAvailability period,
            LocalDate requestedDate,
            LocalDate today,
            LocalTime currentTime,
            List<LocalTime> occupiedStartTimes
    ) {

        int duration = bookingProperties.slotDurationMinutes();

        LocalTime slotStart = period.getStartTime();

        List<AvailableSlotResponse> availableSlots =
                new java.util.ArrayList<>();

        while (true) {

            LocalTime slotEnd = slotStart.plusMinutes(duration);

            // Slot must fit completely inside the working period.
            if (slotEnd.isAfter(period.getEndTime())) {
                break;
            }

            // Do not show slots that have already started.
            boolean isFutureSlot = !requestedDate.equals(today)
                    || slotStart.isAfter(currentTime);

            boolean isOccupied = occupiedStartTimes.contains(slotStart);

            if (isFutureSlot && !isOccupied) {
                availableSlots.add(
                        new AvailableSlotResponse(slotStart, slotEnd)
                );
            }

            slotStart = slotEnd;
        }

        return availableSlots;
    }

    private void validateBookingDate(LocalDate date) {

        if (date == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "BOOKING_DATE_REQUIRED",
                    "Appointment date is required."
            );
        }

        LocalDate today = timeProvider.today();

        LocalDate maximumDate = today.plusDays(
                bookingProperties.advanceBookingDays()
        );

        if (date.isBefore(today)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "PAST_BOOKING_DATE",
                    "Appointments cannot be booked for past dates."
            );
        }

        if (date.isAfter(maximumDate)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "BOOKING_WINDOW_EXCEEDED",
                    "Appointment date exceeds the advance booking window."
            );
        }
    }
}