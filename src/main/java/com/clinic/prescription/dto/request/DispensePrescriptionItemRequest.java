package com.clinic.prescription.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record DispensePrescriptionItemRequest(
        @NotNull @Min(1) @Max(1000000) Integer quantity,
        UUID stockItemId
) {}
