
package com.clinic.otp.service;

import com.clinic.common.time.TimeProvider;
import com.clinic.exception.exceptions.ApiException;
import com.clinic.exception.exceptions.TwilioDeliveryException;
import com.clinic.otp.config.OtpProperties;
import com.clinic.otp.dto.request.SendOtpRequest;
import com.clinic.otp.dto.request.VerifyOtpRequest;
import com.clinic.otp.dto.response.SendOtpResponse;
import com.clinic.otp.model.entity.OtpChallenge;
import com.clinic.otp.model.enums.OtpStatus;
import com.clinic.otp.repository.OtpChallengeRepository;
import com.clinic.audit.service.AuditLogService;
import com.clinic.util.WhatsAppPhoneNumber;
import com.clinic.whatsapp.service.OtpWhatsAppSender;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OtpServiceImpl implements OtpService {

    private static final String PUBLIC_ACTOR = "PUBLIC_BOOKING";

    private final OtpChallengeRepository repository;
    private final OtpGenerator generator;
    private final OtpHashService hashService;
    private final OtpRateLimitService rateLimitService;
    private final OtpWhatsAppSender whatsAppSender;
    private final OtpProperties properties;
    private final AuditLogService auditLogService;
    private final TimeProvider timeProvider;

    @Override
    @Transactional(noRollbackFor = TwilioDeliveryException.class)
    public SendOtpResponse sendBookingOtp(
            SendOtpRequest request,
            String clientIp
    ) {
        String phone = WhatsAppPhoneNumber.normalize(request.phone());

        rateLimitService.checkCanSend(phone, clientIp);

        String otp = generator.generate();
        Instant now = timeProvider.now();
        Instant expiresAt = now.plusSeconds(
                properties.expiryMinutes() * 60L
        );

        repository.supersedePendingByPhone(phone);

        OtpChallenge challenge = OtpChallenge.create(
                phone,
                hashService.hash(phone, otp),
                clientIp,
                expiresAt
        );

        challenge = repository.save(challenge);

        try {
            whatsAppSender.sendBookingOtp(phone, otp);
        } catch (RuntimeException ex) {
            challenge.supersede();

            auditLogService.recordSecurityEvent(
                    null,
                    PUBLIC_ACTOR,
                    "BOOKING_OTP_DELIVERY_FAILED",
                    "OTP_CHALLENGE",
                    challenge.getId().toString(),
                    clientIp,
                    "WhatsApp OTP delivery failed"
            );

            throw new TwilioDeliveryException(
                    "Unable to send verification code. Please try again."
            );
        }

        auditLogService.recordBusinessEvent(
                null,
                PUBLIC_ACTOR,
                "BOOKING_OTP_SENT",
                "OTP_CHALLENGE",
                challenge.getId().toString(),
                clientIp,
                "Booking OTP delivery submitted"
        );

        return new SendOtpResponse(
                challenge.getId(),
                expiresAt,
                properties.resendCooldownSeconds()
        );
    }


    @Override
    @Transactional(
            propagation = Propagation.REQUIRES_NEW,
            noRollbackFor = ApiException.class
    )
    public void verifyBookingOtp(VerifyOtpRequest request, String clientIp) {

        String phone = WhatsAppPhoneNumber.normalize(request.phone());

        OtpChallenge challenge = repository
                .findByIdAndPhoneForUpdate(request.challengeId(), phone)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "OTP_INVALID",
                        "Invalid or expired verification request"
                ));

        Instant now = timeProvider.now();

        if (challenge.getStatus() != OtpStatus.PENDING) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "OTP_NOT_PENDING",
                    "This OTP can no longer be used"
            );
        }

        if (!challenge.getExpiresAt().isAfter(now)) {
            challenge.expire();

            auditLogService.recordSecurityEvent(
                    null,
                    "PUBLIC_BOOKING",
                    "OTP_EXPIRED",
                    "OTP_CHALLENGE",
                    challenge.getId().toString(),
                    clientIp,
                    "Booking OTP expired"
            );

            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "OTP_EXPIRED",
                    "OTP has expired. Request a new OTP."
            );
        }

        boolean valid = hashService.matches(
                phone,
                request.otp(),
                challenge.getOtpHash()
        );

        if (!valid) {

            challenge.recordFailedAttempt(properties.maxAttempts());

            auditLogService.recordSecurityEvent(
                    null,
                    "PUBLIC_BOOKING",
                    "OTP_VERIFICATION_FAILED",
                    "OTP_CHALLENGE",
                    challenge.getId().toString(),
                    clientIp,
                    "Invalid OTP attempt. Attempt count: "
                            + challenge.getAttemptCount()
            );

            if (challenge.getStatus() == OtpStatus.LOCKED) {
                throw new ApiException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "OTP_LOCKED",
                        "Too many incorrect attempts. Request a new OTP."
                );
            }

            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "OTP_INVALID",
                    "Incorrect OTP"
            );
        }

        challenge.markVerified(now);

        auditLogService.recordBusinessEvent(
                null,
                "PUBLIC_BOOKING",
                "OTP_VERIFIED",
                "OTP_CHALLENGE",
                challenge.getId().toString(),
                clientIp,
                "Booking OTP successfully verified"
        );
    }

    @Override
    @Transactional
    public void consumeVerifiedChallenge(UUID challengeId, String rawPhone) {

        String phone = WhatsAppPhoneNumber.normalize(rawPhone);

        OtpChallenge challenge = repository
                .findByIdAndPhoneForUpdate(challengeId, phone)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "OTP_INVALID",
                        "Invalid verification request"
                ));

        Instant now = timeProvider.now();

        if (challenge.getStatus() != OtpStatus.VERIFIED) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "OTP_NOT_VERIFIED",
                    "Verify your phone number before booking"
            );
        }

        if (!challenge.getExpiresAt().isAfter(now)) {
            challenge.expire();

            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "OTP_EXPIRED",
                    "Verification has expired. Verify your phone number again."
            );
        }

        challenge.consume(now);
    }
}
