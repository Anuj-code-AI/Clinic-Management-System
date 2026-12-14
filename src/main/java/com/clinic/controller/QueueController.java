package com.clinic.controller;

import com.clinic.dto.request.CancelQueueRequest;
import com.clinic.dto.response.QueueEntryResponse;
import com.clinic.model.enums.QueueSource;
import com.clinic.model.enums.QueueStatus;
import com.clinic.payload.ApiResponse;
import com.clinic.security.CustomUserDetails;
import com.clinic.service.QueueService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/queue")
@RequiredArgsConstructor
public class QueueController {

    private final QueueService queueService;

    @GetMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'STAFF')")
    public ResponseEntity<ApiResponse<Page<QueueEntryResponse>>> getQueue(
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) QueueStatus status,
            @RequestParam(required = false) QueueSource source,
            @RequestParam(required = false) String search,
            @PageableDefault(
                    size = 50,
                    sort = "queueNumber",
                    direction = Sort.Direction.ASC
            ) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Queue loaded successfully",
                queueService.getQueue(
                        date, status, source, search, pageable
                )
        ));
    }

    @PatchMapping("/{id}/start")
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<ApiResponse<QueueEntryResponse>> startConsultation(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Consultation started",
                queueService.startConsultation(id, principal, request)
        ));
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<ApiResponse<QueueEntryResponse>> completeConsultation(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Consultation completed",
                queueService.completeConsultation(id, principal, request)
        ));
    }

    @PatchMapping("/{id}/skip")
    @PreAuthorize("hasAnyRole('DOCTOR', 'STAFF')")
    public ResponseEntity<ApiResponse<QueueEntryResponse>> skipPatient(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Patient skipped",
                queueService.skipPatient(id, principal, request)
        ));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('DOCTOR', 'STAFF')")
    public ResponseEntity<ApiResponse<QueueEntryResponse>> cancelQueueEntry(
            @PathVariable UUID id,
            @Valid @RequestBody CancelQueueRequest cancelRequest,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Queue entry cancelled",
                queueService.cancelQueueEntry(
                        id,
                        cancelRequest.reason(),
                        principal,
                        request
                )
        ));
    }

    @PatchMapping("/{id}/check-in")
    @PreAuthorize("hasAnyRole('DOCTOR', 'STAFF')")
    public ResponseEntity<ApiResponse<QueueEntryResponse>> checkIn(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Patient checked in successfully",
                queueService.checkIn(id, principal, request)
        ));
    }
}
