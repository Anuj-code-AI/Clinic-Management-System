package com.clinic.dto.response;

import com.clinic.model.enums.Gender;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record PatientResponse(
        UUID id,
        String fullName,
        String phone,
        String email,
        LocalDate dateOfBirth,
        Gender gender,
        String address,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {}
