package com.clinic.dto.request;

import com.clinic.model.enums.Gender;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record WalkInRequest(

        UUID patientId,

        @Size(max = 150)
        String fullName,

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
