package com.clinic.controller;

import com.clinic.dto.request.DoctorAvailabilityRequest;
import com.clinic.dto.request.UpdateAvailabilityStatusRequest;
import com.clinic.dto.response.DoctorAvailabilityResponse;
import com.clinic.payload.ApiResponse;
import com.clinic.security.CustomUserDetails;
import com.clinic.service.DoctorAvailabilityService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/doctor-availability")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasAnyRole('DOCTOR', 'STAFF')")
public class DoctorAvailabilityController {

    private final DoctorAvailabilityService availabilityService;

    @PostMapping
    public ResponseEntity<ApiResponse<DoctorAvailabilityResponse>> createAvailability(
            @Valid @RequestBody DoctorAvailabilityRequest request,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest) {

        DoctorAvailabilityResponse response =
                availabilityService.createAvailability(request, principal, httpRequest);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Doctor availability created successfully", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<DoctorAvailabilityResponse>>> getAllAvailability() {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Doctor availability list loaded successfully",
                        availabilityService.getAllAvailability()
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DoctorAvailabilityResponse>> getAvailabilityById(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Doctor availability loaded successfully",
                        availabilityService.getAvailabilityById(id)
                )
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<DoctorAvailabilityResponse>> updateAvailability(
            @PathVariable UUID id,
            @Valid @RequestBody DoctorAvailabilityRequest request,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest) {

        DoctorAvailabilityResponse response =
                availabilityService.updateAvailability(id, request, principal, httpRequest);

        return ResponseEntity.ok(
                ApiResponse.success("Doctor availability updated successfully", response)
        );
    }

    @PatchMapping("/{id}/active")
    public ResponseEntity<ApiResponse<DoctorAvailabilityResponse>> updateAvailabilityStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAvailabilityStatusRequest request,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest) {

        DoctorAvailabilityResponse response =
                availabilityService.updateAvailabilityStatus(
                        id, request.active(), principal, httpRequest
                );

        return ResponseEntity.ok(
                ApiResponse.success("Doctor availability status updated successfully", response)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteAvailability(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest) {

        availabilityService.deleteAvailability(id, principal, httpRequest);

        return ResponseEntity.ok(
                ApiResponse.success("Doctor availability deleted successfully", null)
        );
    }
}