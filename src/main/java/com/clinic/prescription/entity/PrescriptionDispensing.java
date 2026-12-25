package com.clinic.prescription.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "prescription_dispensing")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PrescriptionDispensing {
    public enum Action { DISPENSE, REVERSAL }
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prescription_item_id", nullable = false) private PrescriptionItem prescriptionItem;
    @Column(name = "stock_item_id", nullable = false) private UUID stockItemId;
    @Column(nullable = false) private Integer quantity;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Action action;
    @Column(name = "original_dispensing_id", unique = true) private UUID originalDispensingId;
    @Column(name = "performed_by_user_id", nullable = false) private UUID performedByUserId;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    public static PrescriptionDispensing create(PrescriptionItem item, UUID stockId, int qty, Action action, UUID originalId, UUID actor) {
        PrescriptionDispensing d = new PrescriptionDispensing(); d.prescriptionItem=item; d.stockItemId=stockId; d.quantity=qty; d.action=action; d.originalDispensingId=originalId; d.performedByUserId=actor; d.createdAt=Instant.now(); return d;
    }
}
