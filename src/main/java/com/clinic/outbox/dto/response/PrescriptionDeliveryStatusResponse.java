package com.clinic.outbox.dto.response;

import com.clinic.outbox.model.entity.PrescriptionDeliveryOutbox;
import com.clinic.outbox.model.enums.DeliveryStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record PrescriptionDeliveryStatusResponse(
        UUID outboxId,
        UUID prescriptionId,
        DeliveryStatus status,
        int attemptCount,
        int maxAttempts,
        String twilioMessageSid,
        String lastError,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static PrescriptionDeliveryStatusResponse from(
            PrescriptionDeliveryOutbox entry
    ) {
        return new PrescriptionDeliveryStatusResponse(
                entry.getId(),
                entry.getPrescriptionId(),
                entry.getStatus(),
                entry.getAttemptCount(),
                entry.getMaxAttempts(),
                entry.getTwilioMessageSid(),
                entry.getLastError(),
                entry.getCreatedAt(),
                entry.getUpdatedAt()
        );
    }
}