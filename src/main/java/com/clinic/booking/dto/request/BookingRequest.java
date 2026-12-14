package com.clinic.booking.dto.request;

import com.clinic.model.enums.Gender;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record BookingRequest(

        @NotBlank
        @Size(max = 150)
        String fullName,

        @NotBlank
        @Pattern(regexp = "^\\+[1-9]\\d{7,14}$")
        String phone,

        @Email
        @Size(max = 150)
        String email,

        @Past
        LocalDate dateOfBirth,

        Gender gender,

        @Size(max = 500)
        String address,

        @NotNull
        LocalDate appointmentDate,

        @NotNull
        LocalTime startTime,

        @NotNull
        UUID otpChallengeId

) {
}