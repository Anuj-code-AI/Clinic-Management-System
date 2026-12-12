package com.clinic.dto.response;

import com.clinic.model.enums.Role;
import java.time.Instant;
import java.util.UUID;

public record UserSummary(
        UUID id,
        String username,
        String email,
        Role role,
        boolean active,
        Instant createdAt
) {}
