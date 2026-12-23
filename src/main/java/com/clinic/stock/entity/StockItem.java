package com.clinic.stock.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "stock_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 30)
    private String unit;

    // Changed only through StockItemRepository.applyDelta (atomic SQL update).
    @Column(name = "quantity_on_hand", nullable = false, insertable = false, updatable = false)
    private Integer quantityOnHand;

    @Column(name = "reorder_level", nullable = false)
    private Integer reorderLevel;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static StockItem create(String name, String unit, int reorderLevel, LocalDate expiryDate) {
        StockItem item = new StockItem();
        item.name = name.trim();
        item.unit = unit.trim();
        item.reorderLevel = reorderLevel;
        item.expiryDate = expiryDate;
        Instant now = Instant.now();
        item.createdAt = now;
        item.updatedAt = now;
        return item;
    }
}
