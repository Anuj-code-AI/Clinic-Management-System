package com.clinic.booking.dto.response;

import com.clinic.appointment.model.enums.AppointmentStatus;
import com.clinic.model.enums.QueueStatus;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record BookingResponse(

        UUID appointmentId,
        String bookingReference,

        LocalDate appointmentDate,
        LocalTime startTime,
        LocalTime endTime,

        AppointmentStatus appointmentStatus,

        UUID queueEntryId,
        Integer queueNumber,
        QueueStatus queueStatus,

        String timezone

) {
}
