package com.clinic.dto.request;

import com.clinic.model.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUser(

        @NotBlank
        @Size(min = 3, max = 120)
        String username,

        @NotBlank
        @Email
        @Size(max = 160)
        String email,

        @NotNull
        Role role

) {}
