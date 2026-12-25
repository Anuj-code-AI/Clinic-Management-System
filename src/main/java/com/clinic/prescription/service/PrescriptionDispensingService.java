package com.clinic.prescription.service;

import com.clinic.exception.exceptions.ResourceConflictException;
import com.clinic.exception.exceptions.ResourceNotFoundException;
import com.clinic.model.enums.Role;
import com.clinic.notification.sse.SseAfterCommitPublisher;
import com.clinic.notification.sse.SseEventType;
import com.clinic.prescription.dto.request.DispensePrescriptionItemRequest;
import com.clinic.prescription.dto.response.DispensingResponse;
import com.clinic.prescription.dto.response.DispensingRecordResponse;
import com.clinic.prescription.dto.response.StaffPrescriptionResponse;
import com.clinic.prescription.entity.Prescription;
import com.clinic.prescription.entity.PrescriptionDispensing;
import com.clinic.prescription.entity.PrescriptionItem;
import com.clinic.prescription.enums.PrescriptionStatus;
import com.clinic.model.enums.QueueStatus;
import com.clinic.prescription.repository.PrescriptionDispensingRepository;
import com.clinic.prescription.repository.PrescriptionRepository;
import com.clinic.security.CustomUserDetails;
import com.clinic.audit.service.AuditLogService;
import com.clinic.stock.entity.StockMovement;
import com.clinic.stock.entity.StockItem;
import com.clinic.stock.repository.StockItemRepository;
import com.clinic.stock.repository.StockMovementRepository;
import com.clinic.util.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.Set;
import java.util.List;
import java.util.UUID;

@Service @RequiredArgsConstructor
public class PrescriptionDispensingService {
    private final PrescriptionRepository prescriptions;
    private final PrescriptionDispensingRepository dispensing;
    private final StockItemRepository stockItems;
    private final StockMovementRepository stockMovements;
    private final AuditLogService audit;
    private final ClientIpResolver ipResolver;
    private final SseAfterCommitPublisher sse;

    @Transactional(readOnly = true)
    public StaffPrescriptionResponse getForQueueEntry(UUID queueEntryId) {
        Prescription p = prescriptions.findByQueueEntry_Id(queueEntryId)
                .orElseThrow(() -> new ResourceNotFoundException("Prescription not found for this visit"));
        if (p.getQueueEntry().getStatus() != QueueStatus.COMPLETED) {
            throw new ResourceConflictException("Prescription is available to staff only after consultation is completed");
        }
        if (p.getStatus() != PrescriptionStatus.FINALIZED) {
            throw new ResourceConflictException("Prescription is not finalized for dispensing");
        }
        return StaffPrescriptionResponse.from(p);
    }

    @Transactional(readOnly = true)
    public List<DispensingRecordResponse> history(UUID prescriptionId, UUID itemId) {
        Prescription p = prescriptions.findDetailedById(prescriptionId)
                .orElseThrow(() -> new ResourceNotFoundException("Prescription not found"));
        ensureConsultationCompleted(p);
        boolean belongs = p.getItems().stream().anyMatch(i -> i.getId().equals(itemId));
        if (!belongs) throw new ResourceNotFoundException("Prescription item not found");
        return dispensing.findByPrescriptionItem_IdOrderByCreatedAtDesc(itemId).stream().map(DispensingRecordResponse::from).toList();
    }

    @Transactional
    public DispensingResponse dispense(UUID prescriptionId, UUID itemId, DispensePrescriptionItemRequest req, CustomUserDetails actor, HttpServletRequest http) {
        Prescription p = prescriptions.findByIdForUpdate(prescriptionId).orElseThrow(() -> new ResourceNotFoundException("Prescription not found"));
        if (p.getQueueEntry().getStatus() != QueueStatus.COMPLETED) {
            throw new ResourceConflictException("Medicines can be dispensed only after consultation is completed");
        }
        if (p.getStatus() != PrescriptionStatus.FINALIZED) {
            throw new ResourceConflictException("Only finalized prescriptions can be dispensed");
        }
        PrescriptionItem item = p.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Prescription item not found"));
        if (item.isDispensingClosed()) {
            throw new ResourceConflictException("Dispensing for this prescription item is closed; remaining quantity cannot be dispensed later");
        }
        if (req.quantity() > item.getPendingQuantity()) {
            throw new ResourceConflictException("Dispensed quantity exceeds pending prescribed quantity");
        }

        // A doctor may prescribe a medicine that is not in the inventory catalogue.
        // Staff can optionally map that prescription line to an inventory item at dispense time.
        StockItem selectedStockItem;
        if (item.getStockItem() != null) {
            if (req.stockItemId() != null && !item.getStockItem().getId().equals(req.stockItemId())) {
                throw new ResourceConflictException("Selected inventory item does not match the prescription's linked item");
            }
            selectedStockItem = stockItems.findByIdAndActiveTrue(item.getStockItem().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Active inventory item not found"));
        } else {
            if (req.stockItemId() == null) {
                throw new ResourceConflictException("Select an inventory item before recording a stock dispense");
            }
            selectedStockItem = stockItems.findByIdAndActiveTrue(req.stockItemId())
                    .orElseThrow(() -> new ResourceNotFoundException("Active inventory item not found"));
            item.linkStockItemForDispensing(selectedStockItem);
        }
        UUID stockId = selectedStockItem.getId();
        if (stockItems.applyDelta(stockId, -req.quantity(), Instant.now()) == 0) {
            throw new ResourceConflictException("Insufficient stock or inventory item is inactive");
        }
        int after = stockItems.currentQuantity(stockId);
        item.recordDispensed(req.quantity());
        PrescriptionDispensing saved = dispensing.save(PrescriptionDispensing.create(item, stockId, req.quantity(), PrescriptionDispensing.Action.DISPENSE, null, actor.getId()));
        stockMovements.save(StockMovement.of(stockId, StockMovement.Type.DISPENSE, -req.quantity(), after, "Prescription " + prescriptionId + " item " + itemId, actor.getId()));
        audit.recordBusinessEvent(actor.getId(), actor.getUsername(), "PRESCRIPTION_ITEM_DISPENSED", "PRESCRIPTION", prescriptionId.toString(), ipResolver.resolveClientIp(http), "Item " + itemId + "; quantity " + req.quantity() + "; stock after " + after);
        sse.publish(SseEventType.STOCK_UPDATED, stockId, Set.of(Role.DOCTOR, Role.STAFF));
        return new DispensingResponse(saved.getId(), prescriptionId, itemId, stockId, req.quantity(), item.getDispensedQuantity(), item.getPendingQuantity(), after, saved.getCreatedAt());
    }

    @Transactional
    public com.clinic.prescription.dto.response.PrescriptionItemResponse closeUndispensed(
            UUID prescriptionId, UUID itemId, CustomUserDetails actor, HttpServletRequest http) {
        Prescription p = prescriptions.findByIdForUpdate(prescriptionId)
                .orElseThrow(() -> new ResourceNotFoundException("Prescription not found"));
        if (p.getQueueEntry().getStatus() != QueueStatus.COMPLETED || p.getStatus() != PrescriptionStatus.FINALIZED) {
            throw new ResourceConflictException("Only finalized prescriptions for completed consultations can be closed for dispensing");
        }
        PrescriptionItem item = p.getItems().stream().filter(i -> i.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Prescription item not found"));
        if (item.isDispensingClosed()) {
            throw new ResourceConflictException("Dispensing for this prescription item is already closed");
        }
        item.closeUndispensed();
        audit.recordBusinessEvent(actor.getId(), actor.getUsername(), "PRESCRIPTION_ITEM_DISPENSING_CLOSED",
                "PRESCRIPTION", prescriptionId.toString(), ipResolver.resolveClientIp(http),
                "Item " + itemId + "; permanently unfulfilled quantity " + item.getPendingQuantity());
        return com.clinic.prescription.dto.response.PrescriptionItemResponse.from(item);
    }

    @Transactional
    public DispensingResponse reverse(UUID prescriptionId, UUID itemId, UUID dispensingId, CustomUserDetails actor, HttpServletRequest http) {
        Prescription p = prescriptions.findByIdForUpdate(prescriptionId).orElseThrow(() -> new ResourceNotFoundException("Prescription not found"));
        ensureConsultationCompleted(p);
        PrescriptionItem item = p.getItems().stream().filter(i -> i.getId().equals(itemId)).findFirst().orElseThrow(() -> new ResourceNotFoundException("Prescription item not found"));
        PrescriptionDispensing original = dispensing.findByIdForUpdate(dispensingId).orElseThrow(() -> new ResourceNotFoundException("Dispensing record not found"));
        if (original.getAction() != PrescriptionDispensing.Action.DISPENSE || !original.getPrescriptionItem().getId().equals(itemId) || !p.getId().equals(original.getPrescriptionItem().getPrescription().getId())) throw new ResourceConflictException("Dispensing record does not belong to this prescription item");
        if (dispensing.existsByOriginalDispensingId(dispensingId)) throw new ResourceConflictException("This dispensing record has already been reversed");
        UUID stockId = original.getStockItemId();
        if (stockItems.applyReversalDelta(stockId, original.getQuantity(), Instant.now()) == 0) throw new ResourceConflictException("Unable to restore stock; inventory item may be inactive");
        int after = stockItems.currentQuantity(stockId);
        item.reverseDispensed(original.getQuantity());
        PrescriptionDispensing reversal = dispensing.save(PrescriptionDispensing.create(item, stockId, original.getQuantity(), PrescriptionDispensing.Action.REVERSAL, dispensingId, actor.getId()));
        stockMovements.save(StockMovement.of(stockId, StockMovement.Type.ADJUST, original.getQuantity(), after, "Reversal of dispensing " + dispensingId, actor.getId()));
        audit.recordBusinessEvent(actor.getId(), actor.getUsername(), "PRESCRIPTION_DISPENSING_REVERSED", "PRESCRIPTION", prescriptionId.toString(), ipResolver.resolveClientIp(http), "Dispensing " + dispensingId + " reversed; quantity " + original.getQuantity());
        sse.publish(SseEventType.STOCK_UPDATED, stockId, Set.of(Role.DOCTOR, Role.STAFF));
        return new DispensingResponse(reversal.getId(), prescriptionId, itemId, stockId, -original.getQuantity(), item.getDispensedQuantity(), item.getPendingQuantity(), after, reversal.getCreatedAt());
    }
    private void ensureConsultationCompleted(Prescription prescription) {
        if (prescription.getQueueEntry().getStatus() != QueueStatus.COMPLETED) {
            throw new ResourceConflictException("Staff prescription access is available only after consultation is completed");
        }
    }

}
