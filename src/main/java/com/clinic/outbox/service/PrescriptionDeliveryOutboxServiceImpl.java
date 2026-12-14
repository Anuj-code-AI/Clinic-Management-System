package com.clinic.outbox.service;

import com.clinic.outbox.model.entity.PrescriptionDeliveryOutbox;
import com.clinic.outbox.repository.PrescriptionDeliveryOutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PrescriptionDeliveryOutboxServiceImpl
        implements PrescriptionDeliveryOutboxService {

    private final PrescriptionDeliveryOutboxRepository repository;

    @Override
    @Transactional
    public void enqueue(
            UUID prescriptionId,
            UUID patientId,
            String recipientPhone
    ) {
        repository.save(
                PrescriptionDeliveryOutbox.create(
                        prescriptionId,
                        patientId,
                        recipientPhone
                )
        );
    }
}
