package com.clinic.dto.request;

import com.clinic.model.enums.Gender;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreatePatientRequest(

        @NotBlank
        @Size(max = 150)
        String fullName,

        @NotBlank
        @Size(max = 20)
        String phone,

        @Email
        @Size(max = 150)
        String email,

        LocalDate dateOfBirth,

        Gender gender,

        @Size(max = 500)
        String address

) {}
