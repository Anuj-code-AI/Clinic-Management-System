package com.clinic.prescription.entity;

import com.clinic.exception.exceptions.ResourceConflictException;
import com.clinic.model.entity.Patient;
import com.clinic.model.entity.QueueEntry;
import com.clinic.model.entity.User;
import com.clinic.model.enums.QueueStatus;
import com.clinic.prescription.enums.PrescriptionStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "prescriptions",
        indexes = {
                @Index(name = "idx_prescriptions_patient_id", columnList = "patient_id"),
                @Index(name = "idx_prescriptions_doctor_id", columnList = "doctor_user_id"),
                @Index(name = "idx_prescriptions_created_at", columnList = "created_at")
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Prescription {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "queue_entry_id", nullable = false, unique = true)
    private QueueEntry queueEntry;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_user_id", nullable = false)
    private User doctor;

    @Column(name = "patient_name_snapshot", nullable = false, length = 150)
    private String patientNameSnapshot;

    @Column(name = "patient_phone_snapshot", nullable = false, length = 20)
    private String patientPhoneSnapshot;

    @Column(name = "doctor_name_snapshot", nullable = false, length = 120)
    private String doctorNameSnapshot;

    @Column(columnDefinition = "TEXT")
    private String diagnosis;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "follow_up_date")
    private LocalDate followUpDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PrescriptionStatus status;

    @OneToMany(
            mappedBy = "prescription",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("sortOrder ASC")
    private List<PrescriptionItem> items = new ArrayList<>();

    @Column(name = "prescribed_at", nullable = false)
    private Instant prescribedAt;

    @Column(name = "finalized_at")
    private Instant finalizedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static Prescription create(
            QueueEntry queueEntry,
            Patient patient,
            User doctor,
            String diagnosis,
            String notes,
            LocalDate followUpDate
    ) {
        if (queueEntry.getStatus() != QueueStatus.IN_CONSULTATION
                && queueEntry.getStatus() != QueueStatus.COMPLETED) {
            throw new ResourceConflictException(
                    "Prescription can only be created for an active or completed consultation"
            );
        }

        Instant now = Instant.now();

        Prescription prescription = new Prescription();
        prescription.queueEntry = queueEntry;
        prescription.patient = patient;
        prescription.doctor = doctor;

        prescription.patientNameSnapshot = patient.getFullName();
        prescription.patientPhoneSnapshot = patient.getPhone();
        prescription.doctorNameSnapshot = doctor.getUsername();

        prescription.diagnosis = diagnosis;
        prescription.notes = notes;
        prescription.followUpDate = followUpDate;

        prescription.status = PrescriptionStatus.DRAFT;
        prescription.prescribedAt = now;
        prescription.createdAt = now;
        prescription.updatedAt = now;

        return prescription;
    }

    public void updateDraftMetadata(String diagnosis, String notes, LocalDate followUpDate) {
        ensureDraft();
        this.diagnosis = diagnosis;
        this.notes = notes;
        this.followUpDate = followUpDate;
        this.updatedAt = Instant.now();
    }

    public void addItem(PrescriptionItem item) {
        ensureDraft();

        item.attachTo(this);
        this.items.add(item);
        this.updatedAt = Instant.now();
    }

    public void removeItem(PrescriptionItem item) {
        ensureDraft();

        this.items.remove(item);
        this.updatedAt = Instant.now();
    }

    public void finalizePrescription() {
        ensureDraft();

        if (items.isEmpty()) {
            throw new ResourceConflictException(
                    "A prescription must contain at least one medicine"
            );
        }

        this.status = PrescriptionStatus.FINALIZED;
        this.finalizedAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public void voidPrescription() {
        if (status != PrescriptionStatus.FINALIZED) {
            throw new ResourceConflictException(
                    "Only finalized prescriptions can be voided"
            );
        }

        if (items.stream().anyMatch(item -> item.getDispensedQuantity() != null && item.getDispensedQuantity() > 0)) {
            throw new ResourceConflictException("Dispensed prescription items must be reversed before the prescription can be voided");
        }
        this.status = PrescriptionStatus.VOID;
        this.updatedAt = Instant.now();
    }

    private void ensureDraft() {
        if (status != PrescriptionStatus.DRAFT) {
            throw new ResourceConflictException(
                    "Finalized or void prescriptions cannot be modified"
            );
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}