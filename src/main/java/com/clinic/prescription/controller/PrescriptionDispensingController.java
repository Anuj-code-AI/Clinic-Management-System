package com.clinic.prescription.controller;

import com.clinic.payload.ApiResponse;
import com.clinic.prescription.dto.request.DispensePrescriptionItemRequest;
import com.clinic.prescription.dto.response.DispensingResponse;
import com.clinic.prescription.dto.response.DispensingRecordResponse;
import com.clinic.prescription.dto.response.StaffPrescriptionResponse;
import com.clinic.prescription.service.PrescriptionDispensingService;
import com.clinic.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
import java.util.List;

@RestController @RequestMapping("/api/v1/staff/prescriptions") @RequiredArgsConstructor
@PreAuthorize("hasRole('STAFF')")
public class PrescriptionDispensingController {
    private final PrescriptionDispensingService service;
    @GetMapping("/queue-entry/{queueEntryId}")
    public ResponseEntity<ApiResponse<StaffPrescriptionResponse>> getForQueueEntry(@PathVariable UUID queueEntryId) {
        return ResponseEntity.ok(ApiResponse.success("Prescription retrieved for dispensing", service.getForQueueEntry(queueEntryId)));
    }
    @GetMapping("/{prescriptionId}/items/{itemId}/dispensing")
    public ResponseEntity<ApiResponse<List<DispensingRecordResponse>>> history(@PathVariable UUID prescriptionId, @PathVariable UUID itemId) {
        return ResponseEntity.ok(ApiResponse.success("Dispensing history retrieved", service.history(prescriptionId, itemId)));
    }
    @PostMapping("/{prescriptionId}/items/{itemId}/close-undispensed")
    public ResponseEntity<ApiResponse<com.clinic.prescription.dto.response.PrescriptionItemResponse>> closeUndispensed(
            @PathVariable UUID prescriptionId, @PathVariable UUID itemId,
            @AuthenticationPrincipal CustomUserDetails actor, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.success("Remaining prescription quantity permanently closed",
                service.closeUndispensed(prescriptionId, itemId, actor, http)));
    }
    @PostMapping("/{prescriptionId}/items/{itemId}/dispense")
    public ResponseEntity<ApiResponse<DispensingResponse>> dispense(@PathVariable UUID prescriptionId, @PathVariable UUID itemId, @Valid @RequestBody DispensePrescriptionItemRequest request, @AuthenticationPrincipal CustomUserDetails actor, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.success("Prescription quantity dispensed", service.dispense(prescriptionId, itemId, request, actor, http)));
    }
    @PostMapping("/{prescriptionId}/items/{itemId}/dispensing/{dispensingId}/reverse")
    public ResponseEntity<ApiResponse<DispensingResponse>> reverse(@PathVariable UUID prescriptionId, @PathVariable UUID itemId, @PathVariable UUID dispensingId, @AuthenticationPrincipal CustomUserDetails actor, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.success("Prescription dispensing reversed", service.reverse(prescriptionId, itemId, dispensingId, actor, http)));
    }
}
