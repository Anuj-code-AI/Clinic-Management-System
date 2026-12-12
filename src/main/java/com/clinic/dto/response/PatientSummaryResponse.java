package com.clinic.dto.response;

import com.clinic.model.enums.Gender;

import java.time.Instant;
import java.util.UUID;

public record PatientSummaryResponse(
        UUID id,
        String fullName,
        String phone,
        String email,
        Gender gender,
        boolean active,
        Instant createdAt
) {}