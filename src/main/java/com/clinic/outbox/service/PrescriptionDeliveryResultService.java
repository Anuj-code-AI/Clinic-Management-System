package com.clinic.outbox.service;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface PrescriptionDeliveryResultService {

    void markSubmitted(UUID outboxId, String messageSid);

    void markFailed(
            UUID outboxId,
            String error,
            OffsetDateTime nextAttemptAt
    );

    void markDelivered(String messageSid);

    void markUndelivered(String messageSid, String error);
}
