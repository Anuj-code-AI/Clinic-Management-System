package com.clinic.controller;

import com.clinic.dto.request.CreatePatientRequest;
import com.clinic.dto.response.PatientResponse;
import com.clinic.dto.response.PatientSummaryResponse;
import com.clinic.dto.update.UpdatePatientRequest;
import com.clinic.payload.ApiResponse;
import com.clinic.security.CustomUserDetails;
import com.clinic.service.PatientService;
import com.clinic.util.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients")
@RequiredArgsConstructor
@Validated
public class PatientController {

    private final PatientService patientService;
    private final ClientIpResolver clientIpResolver;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'STAFF')")
    public ResponseEntity<ApiResponse<PatientResponse>> createPatient(
            @Valid @RequestBody CreatePatientRequest request,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        PatientResponse response = patientService.createPatient(
                request,
                principal.getId(),
                principal.getUsername(),
                clientIpResolver.resolveClientIp(httpRequest)
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Patient created successfully",response));
    }

    @GetMapping("/{patientId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'STAFF')")
    public ResponseEntity<ApiResponse<PatientResponse>> getPatient(
            @PathVariable UUID patientId,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Current patient retrieved",
                patientService.getPatient(
                        patientId,
                        principal.getId(),
                        principal.getUsername(),
                        clientIpResolver.resolveClientIp(httpRequest)
                )
        ));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'STAFF')")
    public ResponseEntity<ApiResponse<Page<PatientSummaryResponse>>> searchPatients(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "createdAt",
                    direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Patient summary loaded",
                patientService.searchPatients(
                        search,
                        active,
                        pageable,
                        principal.getId(),
                        principal.getUsername(),
                        clientIpResolver.resolveClientIp(httpRequest)
                )
        ));
    }

    @PatchMapping("/{patientId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'STAFF')")
    public ResponseEntity<ApiResponse<PatientResponse>> updatePatient(
            @PathVariable UUID patientId,
            @Valid @RequestBody UpdatePatientRequest request,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Patient updated successfully",
                patientService.updatePatient(
                        patientId,
                        request,
                        principal.getId(),
                        principal.getUsername(),
                        clientIpResolver.resolveClientIp(httpRequest)
                )
        ));
    }

    @PatchMapping("/{patientId}/deactivate")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR')")
    public ResponseEntity<ApiResponse<Void>> deactivatePatient(
            @PathVariable UUID patientId,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        patientService.deactivatePatient(
                patientId,
                principal.getId(),
                principal.getUsername(),
                clientIpResolver.resolveClientIp(httpRequest)
        );

        return ResponseEntity.ok(
                ApiResponse.success("Patient deactivated",null)
        );
    }

    @PatchMapping("/{patientId}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> activatePatient(
            @PathVariable UUID patientId,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        patientService.activatePatient(
                patientId,
                principal.getId(),
                principal.getUsername(),
                clientIpResolver.resolveClientIp(httpRequest)
        );

        return ResponseEntity.ok(
                ApiResponse.success("Patient activated",null)
        );
    }
}