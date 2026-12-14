package com.clinic.outbox.service;

import com.clinic.outbox.model.entity.PrescriptionDeliveryOutbox;
import com.clinic.outbox.repository.PrescriptionDeliveryOutboxRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PrescriptionDeliveryResultServiceImpl
        implements PrescriptionDeliveryResultService {

    private final PrescriptionDeliveryOutboxRepository repository;

    @Override
    @Transactional
    public void markSubmitted(UUID outboxId, String messageSid) {

        PrescriptionDeliveryOutbox entry = repository.findById(outboxId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Prescription delivery request not found"
                ));

        entry.markSubmitted(messageSid);
    }

    @Override
    @Transactional
    public void markFailed(
            UUID outboxId,
            String error,
            OffsetDateTime nextAttemptAt
    ) {
        PrescriptionDeliveryOutbox entry = repository.findById(outboxId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Prescription delivery request not found"
                ));

        entry.markRetry(error, nextAttemptAt);
    }

    @Override
    @Transactional
    public void markDelivered(String messageSid) {
        repository.findByTwilioMessageSid(messageSid)
                .ifPresent(PrescriptionDeliveryOutbox::markDelivered);
    }

    @Override
    @Transactional
    public void markUndelivered(String messageSid, String error) {
        repository.findByTwilioMessageSid(messageSid)
                .ifPresent(entry -> entry.markUndelivered(error));
    }
}