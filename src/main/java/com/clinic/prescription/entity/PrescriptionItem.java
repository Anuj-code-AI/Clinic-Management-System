package com.clinic.prescription.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(
        name = "prescription_items",
        indexes = {
                @Index(
                        name = "idx_prescription_items_prescription_id",
                        columnList = "prescription_id"
                )
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PrescriptionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prescription_id", nullable = false)
    private Prescription prescription;

    @Column(name = "medicine_name", nullable = false, length = 150)
    private String medicineName;

    @Column(nullable = false, length = 100)
    private String dosage;

    @Column(nullable = false, length = 100)
    private String frequency;

    @Column(name = "duration_days")
    private Integer durationDays;

    @Column(nullable = false)
    private Integer quantity;

    @Column(columnDefinition = "TEXT")
    private String instructions;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    public static PrescriptionItem create(
            String medicineName,
            String dosage,
            String frequency,
            Integer durationDays,
            Integer quantity,
            String instructions,
            Integer sortOrder
    ) {
        PrescriptionItem item = new PrescriptionItem();

        item.medicineName = medicineName;
        item.dosage = dosage;
        item.frequency = frequency;
        item.durationDays = durationDays;
        item.quantity = quantity;
        item.instructions = instructions;
        item.sortOrder = sortOrder;

        return item;
    }

    void attachTo(Prescription prescription) {
        this.prescription = prescription;
    }
}
