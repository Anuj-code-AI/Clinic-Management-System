
package com.clinic.otp.dto.response;

import java.time.Instant;
import java.util.UUID;

public record SendOtpResponse(
        UUID challengeId,
        Instant expiresAt,
        int resendAfterSeconds
) {
}
