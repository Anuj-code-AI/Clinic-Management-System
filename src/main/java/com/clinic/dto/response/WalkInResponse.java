package com.clinic.dto.response;

import com.clinic.model.enums.QueueSource;
import com.clinic.model.enums.QueueStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record WalkInResponse(
        UUID queueEntryId,
        UUID patientId,
        String patientName,
        LocalDate queueDate,
        Integer queueNumber,
        QueueSource source,
        QueueStatus status,
        Instant createdAt
) {}
