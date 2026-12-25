package com.clinic.stock.service;

import com.clinic.exception.exceptions.ApiException;
import com.clinic.security.CustomUserDetails;
import com.clinic.audit.service.AuditLogService;
import com.clinic.notification.sse.SseAfterCommitPublisher;
import com.clinic.notification.sse.SseEventType;
import com.clinic.model.enums.Role;
import com.clinic.stock.dto.StockDtos.*;
import com.clinic.stock.entity.StockItem;
import com.clinic.stock.entity.StockMovement;
import com.clinic.stock.repository.StockItemRepository;
import com.clinic.stock.repository.StockMovementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class StockService {

    private final StockItemRepository items;
    private final StockMovementRepository movements;
    private final AuditLogService audit;
    private final SseAfterCommitPublisher ssePublisher;

    @Transactional(readOnly = true)
    public List<ItemResponse> list() {
        return items.findByActiveTrueOrderByNameAsc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> lowStock() {
        return items.findLowStock().stream().map(this::toResponse).toList();
    }

    @Transactional
    public ItemResponse create(CreateItemRequest req, CustomUserDetails user, String ip) {
        if (items.existsByNameIgnoreCase(req.name().trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "STOCK_ITEM_EXISTS", "An item with this name already exists");
        }
        StockItem saved = items.saveAndFlush(
                StockItem.create(req.name(), req.unit(), req.reorderLevel(), req.expiryDate()));
        audit.recordBusinessEvent(user.getId(), user.getUsername(), "STOCK_ITEM_CREATED",
                "STOCK_ITEM", saved.getId().toString(), ip, "Created stock item");
        ssePublisher.publish(SseEventType.STOCK_UPDATED, saved.getId(), Set.of(Role.DOCTOR, Role.STAFF));
        return toResponse(items.findById(saved.getId()).orElseThrow());
    }

    @Transactional
    public MovementResponse move(UUID itemId, MovementRequest req, CustomUserDetails user, String ip) {
        int delta = switch (req.type()) {
            case RECEIVE -> req.quantity();
            case DISPENSE, WRITE_OFF -> -req.quantity();
            case ADJUST -> {
                if (req.increase() == null || req.reason() == null || req.reason().isBlank()) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "ADJUST_NEEDS_REASON",
                            "Adjustments need a direction and a reason");
                }
                yield req.increase() ? req.quantity() : -req.quantity();
            }
        };

        if (!items.existsById(itemId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "STOCK_ITEM_NOT_FOUND", "Stock item not found");
        }
        if (items.applyDelta(itemId, delta, Instant.now()) == 0) {
            throw new ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                    "Not enough stock, or the item is inactive");
        }

        int after = items.currentQuantity(itemId);
        StockMovement saved = movements.save(
                StockMovement.of(itemId, req.type(), delta, after, req.reason(), user.getId()));

        audit.recordBusinessEvent(user.getId(), user.getUsername(), "STOCK_" + req.type(),
                "STOCK_ITEM", itemId.toString(), ip, "Change " + delta + ", now " + after);
        ssePublisher.publish(SseEventType.STOCK_UPDATED, itemId, Set.of(Role.DOCTOR, Role.STAFF));
        return toResponse(saved);
    }

    @Transactional
    public MovementResponse manualDispense(UUID itemId, ManualDispenseRequest req, CustomUserDetails user, String ip) {
        if (!items.existsById(itemId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "STOCK_ITEM_NOT_FOUND", "Stock item not found");
        }
        int delta = -req.quantity();
        if (items.applyDelta(itemId, delta, Instant.now()) == 0) {
            throw new ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK", "Not enough stock, or the item is inactive");
        }
        int after = items.currentQuantity(itemId);
        StockMovement saved = movements.save(StockMovement.of(itemId, StockMovement.Type.DISPENSE,
                delta, after, "MANUAL DISPENSE: " + req.reason().trim(), user.getId()));
        audit.recordBusinessEvent(user.getId(), user.getUsername(), "STOCK_MANUAL_DISPENSED",
                "STOCK_ITEM", itemId.toString(), ip, "Manual dispense " + req.quantity() + "; stock after " + after);
        ssePublisher.publish(SseEventType.STOCK_UPDATED, itemId, Set.of(Role.DOCTOR, Role.STAFF));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<MovementResponse> history(UUID itemId) {
        return movements.findTop100ByItemIdOrderByCreatedAtDesc(itemId).stream().map(this::toResponse).toList();
    }

    private ItemResponse toResponse(StockItem i) {
        int qty = i.getQuantityOnHand() == null ? 0 : i.getQuantityOnHand();
        boolean expired = i.getExpiryDate() != null && i.getExpiryDate().isBefore(LocalDate.now());
        return new ItemResponse(i.getId(), i.getName(), i.getUnit(), qty, i.getReorderLevel(),
                i.getExpiryDate(), qty <= i.getReorderLevel(), expired);
    }

    private MovementResponse toResponse(StockMovement m) {
        return new MovementResponse(m.getId(), m.getType(), m.getDelta(), m.getQuantityAfter(),
                m.getReason(), m.getPerformedByUserId(), m.getCreatedAt());
    }
}
