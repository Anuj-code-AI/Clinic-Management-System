package com.clinic.prescription.dto.response;

import com.clinic.prescription.entity.Prescription;
import com.clinic.prescription.enums.PrescriptionStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PrescriptionResponse(
        UUID id,
        UUID queueEntryId,
        UUID patientId,
        UUID doctorId,

        String patientName,
        String patientPhone,
        String doctorName,

        String diagnosis,
        String notes,
        LocalDate followUpDate,

        PrescriptionStatus status,

        List<PrescriptionItemResponse> items,

        Instant prescribedAt,
        Instant finalizedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static PrescriptionResponse from(Prescription prescription) {
        return new PrescriptionResponse(
                prescription.getId(),
                prescription.getQueueEntry().getId(),
                prescription.getPatient().getId(),
                prescription.getDoctor().getId(),

                prescription.getPatientNameSnapshot(),
                prescription.getPatientPhoneSnapshot(),
                prescription.getDoctorNameSnapshot(),

                prescription.getDiagnosis(),
                prescription.getNotes(),
                prescription.getFollowUpDate(),

                prescription.getStatus(),

                prescription.getItems().stream()
                        .map(PrescriptionItemResponse::from)
                        .toList(),

                prescription.getPrescribedAt(),
                prescription.getFinalizedAt(),
                prescription.getCreatedAt(),
                prescription.getUpdatedAt()
        );
    }
}