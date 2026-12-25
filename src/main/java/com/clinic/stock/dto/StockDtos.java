package com.clinic.stock.dto;

import com.clinic.stock.entity.StockMovement;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class StockDtos {

    private StockDtos() {}

    public record CreateItemRequest(
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 30) String unit,
            @Min(0) @Max(1_000_000) int reorderLevel,
            LocalDate expiryDate
    ) {}

    /** quantity is always positive; the type decides the direction. For ADJUST, direction is the sign of "adjustBy". */
    public record MovementRequest(
            @NotNull StockMovement.Type type,
            @Min(1) @Max(1_000_000) int quantity,
            Boolean increase,
            @Size(max = 255) String reason
    ) {}

    public record ManualDispenseRequest(
            @Min(1) @Max(1_000_000) int quantity,
            @NotBlank @Size(max = 255) String reason
    ) {}

    public record ItemResponse(UUID id, String name, String unit, int quantityOnHand,
                               int reorderLevel, LocalDate expiryDate, boolean lowStock, boolean expired) {}

    public record MovementResponse(UUID id, StockMovement.Type type, int delta,
                                   int quantityAfter, String reason, UUID performedBy, Instant createdAt) {}
}
