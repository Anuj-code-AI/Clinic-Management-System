package com.clinic.prescription.dto.request;

import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** PATCH semantics: all three properties are replaced; null clears an optional value. */
public record UpdatePrescriptionDraftRequest(
        @Size(max = 10000) String diagnosis,
        @Size(max = 10000) String notes,
        LocalDate followUpDate
) {}
