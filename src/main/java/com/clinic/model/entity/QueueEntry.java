package com.clinic.model.entity;

import com.clinic.appointment.model.entity.Appointment;
import com.clinic.exception.exceptions.ResourceConflictException;
import com.clinic.model.enums.QueueSource;
import com.clinic.model.enums.QueueStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(
        name = "queue_entries",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_queue_date_number",
                        columnNames = {"queue_date", "queue_number"}
                ),
                @UniqueConstraint(
                        name = "uk_queue_appointment",
                        columnNames = {"appointment_id"}
                )
        },
        indexes = {
                @Index(name = "idx_queue_date_status", columnList = "queue_date, status"),
                @Index(name = "idx_queue_patient_id", columnList = "patient_id")
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QueueEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "appointment_id", unique = true)
    private Appointment appointment;

    @Column(name = "queue_date", nullable = false)
    private LocalDate queueDate;

    @Column(name = "queue_number")
    private Integer queueNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 30)
    private QueueSource source;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private QueueStatus status;

    @Column(name = "checked_in_at")
    private Instant checkedInAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static QueueEntry createOnlineReservation(
            Patient patient,
            Appointment appointment,
            LocalDate queueDate
    ) {
        QueueEntry entry = new QueueEntry();
        entry.patient = patient;
        entry.appointment = appointment;
        entry.queueDate = queueDate;
        entry.queueNumber = null;
        entry.source = QueueSource.ONLINE_APPOINTMENT;
        entry.status = QueueStatus.RESERVED;
        entry.createdAt = Instant.now();
        return entry;
    }

    public static QueueEntry createWalkIn(
            Patient patient,
            LocalDate queueDate,
            Integer queueNumber
    ) {
        QueueEntry entry = new QueueEntry();

        entry.patient = patient;
        entry.queueDate = queueDate;
        entry.queueNumber = queueNumber;
        entry.source = QueueSource.WALK_IN;
        entry.status = QueueStatus.WAITING;
        entry.createdAt = Instant.now();

        return entry;
    }

    public void startConsultation() {
        if (this.status != QueueStatus.WAITING) {
            throw new ResourceConflictException(
                    "Only waiting patients can start consultation"
            );
        }

        this.status = QueueStatus.IN_CONSULTATION;
    }

    public void completeConsultation() {
        if (this.status != QueueStatus.IN_CONSULTATION) {
            throw new ResourceConflictException(
                    "Only patients in consultation can be completed"
            );
        }

        this.status = QueueStatus.COMPLETED;
    }

    public void skip() {
        if (this.status != QueueStatus.WAITING) {
            throw new ResourceConflictException(
                    "Only waiting patients can be skipped"
            );
        }

        this.status = QueueStatus.SKIPPED;
    }

    public void cancel() {
        if (this.status != QueueStatus.WAITING
                && this.status != QueueStatus.RESERVED) {
            throw new ResourceConflictException(
                    "Only waiting or reserved entries can be cancelled"
            );
        }

        this.status = QueueStatus.CANCELLED;
    }

    public void checkIn(Integer queueNumber, Instant checkedInAt) {
        if (this.status != QueueStatus.RESERVED) {
            throw new ResourceConflictException(
                    "Only reserved entries can be checked in"
            );
        }
        if (queueNumber == null || queueNumber <= 0) {
            throw new IllegalArgumentException("A positive queue number is required");
        }

        this.queueNumber = queueNumber;
        this.status = QueueStatus.WAITING;
        this.checkedInAt = checkedInAt;
    }

    public void expire() {
        if (this.status != QueueStatus.RESERVED) {
            throw new IllegalStateException(
                    "Only reserved queue entries can expire"
            );
        }

        this.status = QueueStatus.EXPIRED;
    }
}