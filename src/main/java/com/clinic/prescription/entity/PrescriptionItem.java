package com.clinic.prescription.entity;

import jakarta.persistence.*;
import com.clinic.stock.entity.StockItem;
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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stock_item_id")
    private StockItem stockItem;

    @Column(name = "dispensed_quantity", nullable = false)
    private Integer dispensedQuantity = 0;

    /** Once staff records or closes dispensing, any remainder is permanently unfulfillable. */
    @Column(name = "dispensing_closed", nullable = false)
    private boolean dispensingClosed = false;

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
            Integer sortOrder,
            StockItem stockItem
    ) {
        PrescriptionItem item = new PrescriptionItem();

        item.medicineName = medicineName;
        item.dosage = dosage;
        item.frequency = frequency;
        item.durationDays = durationDays;
        item.quantity = quantity;
        item.stockItem = stockItem;
        item.dispensedQuantity = 0;
        item.instructions = instructions;
        item.sortOrder = sortOrder;

        return item;
    }

    /**
     * Links an initially free-text prescription item to inventory only when staff
     * explicitly selects the item during dispensing. Prescription authoring itself
     * remains independent of inventory.
     */
    public void linkStockItemForDispensing(StockItem stockItem) {
        if (this.stockItem == null) {
            this.stockItem = stockItem;
        } else if (!this.stockItem.getId().equals(stockItem.getId())) {
            throw new IllegalStateException("Prescription item is already linked to another stock item");
        }
    }

    public void recordDispensed(int quantity) {
        if (dispensingClosed) {
            throw new IllegalStateException("Dispensing for this prescription item is already closed");
        }
        if (quantity < 1 || dispensedQuantity + quantity > this.quantity) {
            throw new IllegalArgumentException("Dispensed quantity exceeds remaining prescribed quantity");
        }
        this.dispensedQuantity += quantity;
        this.dispensingClosed = true;
    }

    public void closeUndispensed() {
        this.dispensingClosed = true;
    }

    public boolean isDispensingClosed() {
        return dispensingClosed;
    }

    public void reverseDispensed(int quantity) {
        if (quantity < 1 || quantity > dispensedQuantity) {
            throw new IllegalArgumentException("Reversal exceeds dispensed quantity");
        }
        this.dispensedQuantity -= quantity;
    }

    public int getPendingQuantity() {
        return Math.max(0, quantity - (dispensedQuantity == null ? 0 : dispensedQuantity));
    }

    void attachTo(Prescription prescription) {
        this.prescription = prescription;
    }
}
