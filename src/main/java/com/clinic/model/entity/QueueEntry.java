package com.clinic.model.entity;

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

    @Column(name = "queue_number", nullable = false)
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
            LocalDate queueDate,
            Integer queueNumber
    ) {
        QueueEntry entry = new QueueEntry();
        entry.patient = patient;
        entry.appointment = appointment;
        entry.queueDate = queueDate;
        entry.queueNumber = queueNumber;
        entry.source = QueueSource.ONLINE_APPOINTMENT;
        entry.status = QueueStatus.RESERVED;
        entry.createdAt = Instant.now();
        return entry;
    }
}