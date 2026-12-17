
package com.clinic.otp.service;

import com.clinic.common.time.TimeProvider;
import com.clinic.exception.exceptions.ApiException;
import com.clinic.otp.config.OtpProperties;
import com.clinic.otp.repository.OtpChallengeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class OtpRateLimitService {

    private final OtpChallengeRepository repository;
    private final OtpProperties properties;
    private final TimeProvider timeProvider;

    public void checkCanSend(String phone, String ipAddress) {

        Instant now = timeProvider.now();
        Instant hourAgo = now.minus(1, ChronoUnit.HOURS);

        if (repository.countByPhoneAndCreatedAtAfter(phone, hourAgo)
                >= properties.phoneHourlyLimit()) {
            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "OTP_PHONE_RATE_LIMIT",
                    "Too many OTP requests. Please try again later."
            );
        }

        if (ipAddress != null
                && repository.countByRequestIpAndCreatedAtAfter(
                ipAddress, hourAgo
        ) >= properties.ipHourlyLimit()) {
            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "OTP_IP_RATE_LIMIT",
                    "Too many OTP requests. Please try again later."
            );
        }

        repository.findTopByPhoneAndStatusOrderByCreatedAtDesc(
                phone,
                com.clinic.otp.model.enums.OtpStatus.PENDING
        ).ifPresent(challenge -> {
            Instant cooldownEnds = challenge.getCreatedAt()
                    .plusSeconds(properties.resendCooldownSeconds());

            if (now.isBefore(cooldownEnds)) {
                throw new ApiException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "OTP_RESEND_COOLDOWN",
                        "Please wait before requesting another OTP."
                );
            }
        });
    }
}
