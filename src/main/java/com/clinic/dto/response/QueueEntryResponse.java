package com.clinic.dto.response;

import com.clinic.model.entity.QueueEntry;
import com.clinic.model.enums.QueueSource;
import com.clinic.model.enums.QueueStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record QueueEntryResponse(
        UUID id,
        UUID patientId,
        String patientName,
        String patientPhone,
        UUID appointmentId,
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
                entry.getQueueDate(),
                entry.getQueueNumber(),
                entry.getSource(),
                entry.getStatus(),
                entry.getCheckedInAt(),
                entry.getCreatedAt()
        );
    }
}
