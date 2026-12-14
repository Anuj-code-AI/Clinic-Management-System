package com.clinic.outbox.service;

import com.clinic.exception.exceptions.ResourceNotFoundException;
import com.clinic.prescription.enums.PrescriptionStatus;
import com.clinic.prescription.repository.PrescriptionRepository;
import com.clinic.prescription.service.PrescriptionPdfLinkService;
import com.clinic.whatsapp.service.PrescriptionWhatsAppSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PrescriptionDeliveryProcessorImpl
        implements PrescriptionDeliveryProcessor {

    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionPdfLinkService pdfLinkService;
    private final PrescriptionWhatsAppSender whatsappSender;

    @Override
    @Transactional(readOnly = true)
    public String sendPrescription(
            UUID prescriptionId,
            UUID patientId,
            String recipientPhone
    ) {
        var prescription = prescriptionRepository
                .findDetailedById(prescriptionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Prescription not found"));

        if (!prescription.getPatient().getId().equals(patientId)) {
            throw new IllegalStateException(
                    "Prescription patient does not match delivery request"
            );
        }

        if (prescription.getStatus() != PrescriptionStatus.FINALIZED) {
            throw new IllegalStateException(
                    "Only finalized prescriptions can be delivered"
            );
        }

        String pdfUrl = pdfLinkService.createUrl(prescriptionId);

        return whatsappSender.sendPrescription(
                recipientPhone,
                prescription.getPatientNameSnapshot(),
                URI.create(pdfUrl)
        );
    }
}