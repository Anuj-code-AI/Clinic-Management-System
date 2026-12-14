
package com.clinic.otp.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.otp")
public record OtpProperties(
        int length,
        int expiryMinutes,
        int maxAttempts,
        int resendCooldownSeconds,
        int phoneHourlyLimit,
        int ipHourlyLimit,
        String hmacSecret
) {
}
