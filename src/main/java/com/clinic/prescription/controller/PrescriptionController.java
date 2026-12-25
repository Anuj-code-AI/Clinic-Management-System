package com.clinic.prescription.controller;

import com.clinic.outbox.dto.response.PrescriptionDeliveryStatusResponse;
import com.clinic.outbox.service.PrescriptionDeliveryStatusService;
import com.clinic.payload.ApiResponse;
import com.clinic.prescription.dto.request.AddPrescriptionItemRequest;
import com.clinic.prescription.dto.request.CreatePrescriptionRequest;
import com.clinic.prescription.dto.request.UpdatePrescriptionDraftRequest;
import com.clinic.prescription.dto.response.PrescriptionResponse;
import com.clinic.prescription.service.PrescriptionService;
import com.clinic.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/prescriptions")
@RequiredArgsConstructor
@PreAuthorize("hasRole('DOCTOR')")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;
    private final PrescriptionDeliveryStatusService deliveryStatusService;

    @PostMapping
    public ResponseEntity<ApiResponse<PrescriptionResponse>> create(
            @Valid @RequestBody CreatePrescriptionRequest request,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success(
                        "Prescription draft created",
                        prescriptionService.create(
                                request, principal, httpRequest
                        )
                )
        );
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ApiResponse<PrescriptionResponse>> updateDraft(
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePrescriptionDraftRequest request,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.success("Prescription draft updated",
                prescriptionService.updateDraftMetadata(id, request, principal, httpRequest)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PrescriptionResponse>> getById(
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Prescription retrieved",
                        prescriptionService.getById(id)
                )
        );
    }

    @GetMapping("/queue-entry/{queueEntryId}")
    public ResponseEntity<ApiResponse<PrescriptionResponse>> getByQueueEntry(
            @PathVariable UUID queueEntryId
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Prescription retrieved",
                        prescriptionService.getByQueueEntryId(queueEntryId)
                )
        );
    }

    @PostMapping("/{id}/items")
    public ResponseEntity<ApiResponse<PrescriptionResponse>> addItem(
            @PathVariable UUID id,
            @Valid @RequestBody AddPrescriptionItemRequest request,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Prescription item added",
                        prescriptionService.addItem(
                                id, request, principal, httpRequest
                        )
                )
        );
    }

    @DeleteMapping("/{id}/items/{itemId}")
    public ResponseEntity<ApiResponse<PrescriptionResponse>> removeItem(
            @PathVariable UUID id,
            @PathVariable UUID itemId,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Prescription item removed",
                        prescriptionService.removeItem(
                                id, itemId, principal, httpRequest
                        )
                )
        );
    }

    @PatchMapping("/{id}/finalize")
    public ResponseEntity<ApiResponse<PrescriptionResponse>> finalizePrescription(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Prescription finalized",
                        prescriptionService.finalizePrescription(
                                id, principal, httpRequest
                        )
                )
        );
    }

    @PatchMapping("/{id}/void")
    public ResponseEntity<ApiResponse<PrescriptionResponse>> voidPrescription(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Prescription voided",
                        prescriptionService.voidPrescription(
                                id, principal, httpRequest
                        )
                )
        );
    }

    @PostMapping("/{id}/send-whatsapp")
    public ResponseEntity<ApiResponse<Void>> sendWhatsApp(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        prescriptionService.requestWhatsAppDelivery(
                id, principal, httpRequest
        );

        return ResponseEntity.accepted().body(
                ApiResponse.success(
                        "Prescription delivery queued",
                        null
                )
        );
    }

    @GetMapping("/{id}/delivery-status")
    public ResponseEntity<ApiResponse<PrescriptionDeliveryStatusResponse>>
    deliveryStatus(@PathVariable UUID id) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Prescription delivery status retrieved",
                        deliveryStatusService.getLatestStatus(id)
                )
        );
    }
}