package com.clinic.prescription.dto.response;

import com.clinic.prescription.entity.PrescriptionItem;

import java.util.UUID;

public record PrescriptionItemResponse(
        UUID id,
        String medicineName,
        String dosage,
        String frequency,
        Integer durationDays,
        Integer quantity,
        String instructions,
        Integer sortOrder,
        UUID stockItemId,
        Integer dispensedQuantity,
        Integer pendingQuantity,
        boolean dispensingClosed
) {
    public static PrescriptionItemResponse from(PrescriptionItem item) {
        return new PrescriptionItemResponse(
                item.getId(),
                item.getMedicineName(),
                item.getDosage(),
                item.getFrequency(),
                item.getDurationDays(),
                item.getQuantity(),
                item.getInstructions(),
                item.getSortOrder(),
                item.getStockItem() == null ? null : item.getStockItem().getId(),
                item.getDispensedQuantity() == null ? 0 : item.getDispensedQuantity(),
                item.getPendingQuantity(),
                item.isDispensingClosed()
        );
    }
}