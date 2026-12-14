package com.clinic.outbox.dto.request;

import java.util.UUID;

public record PrescriptionDeliveryJob(
        UUID id,
        UUID prescriptionId,
        UUID patientId,
        String recipientPhone,
        int attemptCount,
        int maxAttempts
) {}
