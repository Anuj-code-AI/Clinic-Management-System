package com.clinic.controller;

import com.clinic.dto.request.DoctorAvailabilityRequest;
import com.clinic.dto.request.UpdateAvailabilityStatusRequest;
import com.clinic.dto.response.DoctorAvailabilityResponse;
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
    public ResponseEntity<DoctorAvailabilityResponse> createAvailability(
            @Valid @RequestBody DoctorAvailabilityRequest request,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest) {

        DoctorAvailabilityResponse response =
                availabilityService.createAvailability(request, principal, httpRequest);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<DoctorAvailabilityResponse>> getAllAvailability() {
        return ResponseEntity.ok(
                availabilityService.getAllAvailability()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<DoctorAvailabilityResponse> getAvailabilityById(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                availabilityService.getAvailabilityById(id)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<DoctorAvailabilityResponse> updateAvailability(
            @PathVariable UUID id,
            @Valid @RequestBody DoctorAvailabilityRequest request,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest) {

        DoctorAvailabilityResponse response =
                availabilityService.updateAvailability(id, request, principal, httpRequest);

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/active")
    public ResponseEntity<DoctorAvailabilityResponse> updateAvailabilityStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAvailabilityStatusRequest request,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest) {

        DoctorAvailabilityResponse response =
                availabilityService.updateAvailabilityStatus(
                        id, request.active(), principal, httpRequest
                );

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAvailability(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest) {

        availabilityService.deleteAvailability(id, principal, httpRequest);

        return ResponseEntity.noContent().build();
    }
}