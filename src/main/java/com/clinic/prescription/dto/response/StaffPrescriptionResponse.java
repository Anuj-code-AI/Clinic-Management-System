package com.clinic.prescription.dto.response;

import com.clinic.prescription.entity.Prescription;
import com.clinic.prescription.enums.PrescriptionStatus;
import java.util.List;
import java.util.UUID;

/** Minimal pharmacy-facing view; deliberately excludes diagnosis and clinical notes. */
public record StaffPrescriptionResponse(UUID id, UUID queueEntryId, UUID patientId, String patientName, PrescriptionStatus status, List<PrescriptionItemResponse> items) {
    public static StaffPrescriptionResponse from(Prescription p) {
        return new StaffPrescriptionResponse(p.getId(), p.getQueueEntry().getId(), p.getPatient().getId(), p.getPatientNameSnapshot(), p.getStatus(), p.getItems().stream().map(PrescriptionItemResponse::from).toList());
    }
}
