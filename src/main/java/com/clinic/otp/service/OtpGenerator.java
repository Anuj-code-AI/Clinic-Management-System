
package com.clinic.otp.service;

import com.clinic.otp.config.OtpProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
@RequiredArgsConstructor
public class OtpGenerator {

    private final OtpProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();

    public String generate() {
        int length = properties.length();

        if (length < 6 || length > 10) {
            throw new IllegalStateException("Invalid OTP length configuration");
        }

        StringBuilder otp = new StringBuilder(length);

        for (int i = 0; i < length; i++) {
            otp.append(secureRandom.nextInt(10));
        }

        return otp.toString();
    }
}
