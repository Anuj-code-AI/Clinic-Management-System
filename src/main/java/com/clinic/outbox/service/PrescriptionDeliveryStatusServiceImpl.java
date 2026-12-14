package com.clinic.outbox.service;

import com.clinic.exception.exceptions.ResourceNotFoundException;
import com.clinic.outbox.dto.response.PrescriptionDeliveryStatusResponse;
import com.clinic.outbox.repository.PrescriptionDeliveryOutboxRepository;
import com.clinic.prescription.repository.PrescriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PrescriptionDeliveryStatusServiceImpl
        implements PrescriptionDeliveryStatusService {

    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionDeliveryOutboxRepository outboxRepository;

    @Override
    public PrescriptionDeliveryStatusResponse getLatestStatus(
            UUID prescriptionId
    ) {
        if (!prescriptionRepository.existsById(prescriptionId)) {
            throw new ResourceNotFoundException("Prescription not found");
        }

        return outboxRepository
                .findFirstByPrescriptionIdOrderByCreatedAtDesc(prescriptionId)
                .map(PrescriptionDeliveryStatusResponse::from)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "No delivery request exists for this prescription"
                        ));
    }
}