package com.clinic.prescription.dto.response;
import com.clinic.prescription.entity.PrescriptionDispensing;
import java.time.Instant;
import java.util.UUID;
public record DispensingRecordResponse(UUID id, UUID prescriptionItemId, UUID stockItemId, int quantity, String action, UUID originalDispensingId, UUID performedByUserId, Instant createdAt) {
    public static DispensingRecordResponse from(PrescriptionDispensing d) { return new DispensingRecordResponse(d.getId(), d.getPrescriptionItem().getId(), d.getStockItemId(), d.getQuantity(), d.getAction().name(), d.getOriginalDispensingId(), d.getPerformedByUserId(), d.getCreatedAt()); }
}
