package com.clinic.prescription.dto.response;
import java.time.Instant;
import java.util.UUID;
public record DispensingResponse(UUID dispensingId, UUID prescriptionId, UUID prescriptionItemId, UUID stockItemId, int dispensedNow, int totalDispensed, int pendingQuantity, int stockQuantityAfter, Instant createdAt) {}
