package com.clinic.outbox.model.entity;

import com.clinic.outbox.model.enums.DeliveryStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "prescription_delivery_outbox")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PrescriptionDeliveryOutbox {

    @Id
    private UUID id;

    @Column(name = "prescription_id", nullable = false)
    private UUID prescriptionId;

    @Column(name = "patient_id", nullable = false)
    private UUID patientId;

    @Column(name = "recipient_phone", nullable = false, length = 20)
    private String recipientPhone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeliveryStatus status;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "max_attempts", nullable = false)
    private int maxAttempts;

    @Column(name = "next_attempt_at", nullable = false)
    private OffsetDateTime nextAttemptAt;

    @Column(name = "twilio_message_sid", length = 64)
    private String twilioMessageSid;

    @Column(name = "last_error")
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public static PrescriptionDeliveryOutbox create(
            UUID prescriptionId,
            UUID patientId,
            String recipientPhone
    ) {
        PrescriptionDeliveryOutbox outbox =
                new PrescriptionDeliveryOutbox();

        OffsetDateTime now = OffsetDateTime.now();

        outbox.id = UUID.randomUUID();
        outbox.prescriptionId = prescriptionId;
        outbox.patientId = patientId;
        outbox.recipientPhone = recipientPhone;
        outbox.status = DeliveryStatus.PENDING;
        outbox.attemptCount = 0;
        outbox.maxAttempts = 5;
        outbox.nextAttemptAt = now;
        outbox.createdAt = now;
        outbox.updatedAt = now;

        return outbox;
    }

    public void markProcessing() {
        this.status = DeliveryStatus.PROCESSING;
        this.updatedAt = OffsetDateTime.now();
    }

    public void markSubmitted(String messageSid) {
        this.status = DeliveryStatus.SUBMITTED;
        this.twilioMessageSid = messageSid;
        this.lastError = null;
        this.updatedAt = OffsetDateTime.now();
    }

    public void markRetry(String error, OffsetDateTime nextAttemptAt) {
        this.attemptCount++;
        this.lastError = error;
        this.nextAttemptAt = nextAttemptAt;
        this.status = this.attemptCount >= this.maxAttempts
                ? DeliveryStatus.FAILED
                : DeliveryStatus.PENDING;
        this.updatedAt = OffsetDateTime.now();
    }

    public boolean hasAttemptsRemaining() {
        return this.attemptCount < this.maxAttempts;
    }

    public void markDelivered() {
        if (this.status == DeliveryStatus.DELIVERED) {
            return;
        }

        this.status = DeliveryStatus.DELIVERED;
        this.lastError = null;
        this.updatedAt = OffsetDateTime.now();
    }

    public void markUndelivered(String error) {
        if (this.status == DeliveryStatus.DELIVERED
                || this.status == DeliveryStatus.UNDELIVERED) {
            return;
        }

        this.status = DeliveryStatus.UNDELIVERED;
        this.lastError = error;
        this.updatedAt = OffsetDateTime.now();
    }
}
