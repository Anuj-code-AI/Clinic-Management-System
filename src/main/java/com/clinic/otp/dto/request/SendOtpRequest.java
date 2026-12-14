
package com.clinic.otp.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SendOtpRequest(

        @NotBlank
        @Size(max = 20)
        @Pattern(
                regexp = "^\\+[1-9][0-9]{7,14}$",
                message = "Phone number must be in E.164 format"
        )
        String phone

) {
}
