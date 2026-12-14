package com.clinic.prescription.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record CreatePrescriptionRequest(

        @NotNull
        UUID queueEntryId,

        @Size(max = 10000)
        String diagnosis,

        @Size(max = 10000)
        String notes,

        LocalDate followUpDate
) {}