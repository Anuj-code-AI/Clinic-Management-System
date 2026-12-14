package com.clinic.otp.model.entity;

import com.clinic.otp.model.enums.OtpStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "otp_challenges",
        indexes = {
                @Index(name = "idx_otp_challenges_phone_created", columnList = "phone, created_at"),
                @Index(name = "idx_otp_challenges_status_expires", columnList = "status, expires_at")
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OtpChallenge {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "otp_hash", nullable = false, length = 255)
    private String otpHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OtpStatus status;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "request_ip", length = 64)
    private String requestIp;

    public static OtpChallenge create(
            String phone,
            String otpHash,
            String requestIp,
            Instant expiresAt
    ) {
        OtpChallenge challenge = new OtpChallenge();
        challenge.phone = phone;
        challenge.otpHash = otpHash;
        challenge.requestIp = requestIp;
        challenge.expiresAt = expiresAt;
        challenge.status = OtpStatus.PENDING;
        challenge.attemptCount = 0;
        challenge.createdAt = Instant.now();
        return challenge;
    }

    public void supersede() {
        if (this.status == OtpStatus.PENDING) {
            this.status = OtpStatus.SUPERSEDED;
        }
    }

    public void expire() {
        if (this.status == OtpStatus.PENDING) {
            this.status = OtpStatus.EXPIRED;
        }
    }

    public void recordFailedAttempt(int maxAttempts) {
        if (this.status != OtpStatus.PENDING) {
            throw new IllegalStateException("OTP challenge is not pending");
        }

        this.attemptCount++;

        if (this.attemptCount >= maxAttempts) {
            this.status = OtpStatus.LOCKED;
        }
    }

    public void markVerified(Instant now) {
        if (this.status != OtpStatus.PENDING) {
            throw new IllegalStateException("OTP challenge is not pending");
        }

        this.status = OtpStatus.VERIFIED;
        this.verifiedAt = now;
    }

    public void consume(Instant now) {
        if (this.status != OtpStatus.VERIFIED) {
            throw new IllegalStateException("OTP challenge is not verified");
        }

        this.status = OtpStatus.CONSUMED;
        this.consumedAt = now;
    }
}
