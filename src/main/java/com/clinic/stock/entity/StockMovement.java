package com.clinic.stock.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stock_movements")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockMovement {

    public enum Type { RECEIVE, DISPENSE, ADJUST, WRITE_OFF }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Type type;

    @Column(nullable = false)
    private Integer delta;

    @Column(name = "quantity_after", nullable = false)
    private Integer quantityAfter;

    @Column(length = 255)
    private String reason;

    @Column(name = "performed_by_user_id", nullable = false)
    private UUID performedByUserId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static StockMovement of(UUID itemId, Type type, int delta, int quantityAfter,
                                   String reason, UUID userId) {
        StockMovement m = new StockMovement();
        m.itemId = itemId;
        m.type = type;
        m.delta = delta;
        m.quantityAfter = quantityAfter;
        m.reason = reason;
        m.performedByUserId = userId;
        m.createdAt = Instant.now();
        return m;
    }
}
