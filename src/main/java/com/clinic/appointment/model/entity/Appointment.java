package com.clinic.appointment.model.entity;

import com.clinic.appointment.model.enums.AppointmentSource;
import com.clinic.appointment.model.enums.AppointmentStatus;
import com.clinic.exception.exceptions.ResourceConflictException;
import com.clinic.model.entity.Patient;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(
        name = "appointments",
        indexes = {
                @Index(name = "idx_appointments_patient_id", columnList = "patient_id"),
                @Index(name = "idx_appointments_date_status", columnList = "appointment_date, status")
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @Column(name = "appointment_date", nullable = false)
    private LocalDate appointmentDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private AppointmentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 20)
    private AppointmentSource source;

    @Column(name = "booking_reference", nullable = false, unique = true, length = 40)
    private String bookingReference;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public static Appointment create(
            Patient patient,
            LocalDate appointmentDate,
            LocalTime startTime,
            LocalTime endTime,
            AppointmentSource source,
            String bookingReference
    ) {
        Appointment appointment = new Appointment();
        appointment.patient = patient;
        appointment.appointmentDate = appointmentDate;
        appointment.startTime = startTime;
        appointment.endTime = endTime;
        appointment.source = source;
        appointment.bookingReference = bookingReference;
        appointment.status = AppointmentStatus.BOOKED;
        return appointment;
    }

    public void markCheckedIn() {
        if (status != AppointmentStatus.BOOKED
                && status != AppointmentStatus.CONFIRMED) {
            throw new ResourceConflictException(
                    "Appointment cannot be checked in"
            );
        }

        status = AppointmentStatus.CHECKED_IN;
    }

    public void complete() {
        if (status != AppointmentStatus.CHECKED_IN) {
            throw new ResourceConflictException(
                    "Appointment must be checked in before completion"
            );
        }

        status = AppointmentStatus.COMPLETED;
    }

    public void markNoShow() {
        if (status != AppointmentStatus.BOOKED
                && status != AppointmentStatus.CONFIRMED) {
            throw new ResourceConflictException(
                    "Appointment cannot be marked as no-show"
            );
        }

        status = AppointmentStatus.NO_SHOW;
    }

    public void cancel() {
        if (status == AppointmentStatus.COMPLETED
                || status == AppointmentStatus.CANCELLED
                || status == AppointmentStatus.NO_SHOW) {
            throw new ResourceConflictException(
                    "Appointment cannot be cancelled"
            );
        }

        status = AppointmentStatus.CANCELLED;
    }
}
