package com.clinic.dto.response;

import com.clinic.model.enums.Role;
import java.util.UUID;

public record CreatedUser(
        UUID id,
        String username,
        String email,
        Role role,
        String temporaryPassword
) {}
