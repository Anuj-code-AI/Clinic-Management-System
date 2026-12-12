package com.clinic.dto.response;

import java.time.Instant;

public record AuthResponse(
        String accessToken,
        Instant expiresAt,
        String username,
        String role
) {}
