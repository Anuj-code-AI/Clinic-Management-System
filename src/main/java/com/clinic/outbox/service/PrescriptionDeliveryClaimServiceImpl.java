package com.clinic.outbox.service;


import com.clinic.outbox.dto.request.PrescriptionDeliveryJob;
import com.clinic.outbox.model.entity.PrescriptionDeliveryOutbox;
import com.clinic.outbox.repository.PrescriptionDeliveryOutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PrescriptionDeliveryClaimServiceImpl
        implements PrescriptionDeliveryClaimService {

    private final PrescriptionDeliveryOutboxRepository repository;

    @Override
    @Transactional
    public List<PrescriptionDeliveryJob> claimBatch(int batchSize) {

        List<PrescriptionDeliveryOutbox> pending =
                repository.findPendingForUpdate(batchSize);

        return pending.stream()
                .map(entry -> {
                    entry.markProcessing();

                    return new PrescriptionDeliveryJob(
                            entry.getId(),
                            entry.getPrescriptionId(),
                            entry.getPatientId(),
                            entry.getRecipientPhone(),
                            entry.getAttemptCount(),
                            entry.getMaxAttempts()
                    );
                })
                .toList();
    }
}
