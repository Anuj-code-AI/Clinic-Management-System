package com.clinic.dto.response;

import com.clinic.model.enums.ConsentType;

import java.time.Instant;
import java.util.UUID;

public record PatientConsentResponse(
        UUID id,
        UUID patientId,
        ConsentType consentType,
        boolean granted,
        UUID recordedByUserId,
        Instant recordedAt
) {}
