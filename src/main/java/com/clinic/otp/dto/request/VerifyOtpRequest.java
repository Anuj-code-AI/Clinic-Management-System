package com.clinic.otp.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record VerifyOtpRequest(

        @NotNull
        UUID challengeId,

        @NotBlank
        @Size(max = 20)
        @Pattern(
                regexp = "^\\+[1-9][0-9]{7,14}$",
                message = "Phone number must be in E.164 format"
        )
        String phone,

        @NotBlank
        @Pattern(
                regexp = "^[0-9]{8}$",
                message = "OTP must contain exactly 8 digits"
        )
        String otp

) {}