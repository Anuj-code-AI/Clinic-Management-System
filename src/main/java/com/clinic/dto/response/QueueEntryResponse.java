package com.clinic.dto.response;

import com.clinic.model.entity.QueueEntry;
import com.clinic.model.enums.QueueSource;
import com.clinic.model.enums.QueueStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record QueueEntryResponse(
        UUID id,
        UUID patientId,
        String patientName,
        String patientPhone,
        UUID appointmentId,
        LocalTime appointmentStartTime,
        LocalTime appointmentEndTime,
        String bookingReference,
        LocalDate queueDate,
        Integer queueNumber,
        QueueSource source,
        QueueStatus status,
        Instant checkedInAt,
        Instant createdAt
) {
    public static QueueEntryResponse from(QueueEntry entry) {
        return new QueueEntryResponse(
                entry.getId(),
                entry.getPatient().getId(),
                entry.getPatient().getFullName(),
                entry.getPatient().getPhone(),
                entry.getAppointment() != null
                        ? entry.getAppointment().getId()
                        : null,
                entry.getAppointment() != null
                        ? entry.getAppointment().getStartTime()
                        : null,
                entry.getAppointment() != null
                        ? entry.getAppointment().getEndTime()
                        : null,
                entry.getAppointment() != null
                        ? entry.getAppointment().getBookingReference()
                        : null,
                entry.getQueueDate(),
                entry.getQueueNumber(),
                entry.getSource(),
                entry.getStatus(),
                entry.getCheckedInAt(),
                entry.getCreatedAt()
        );
    }
}
