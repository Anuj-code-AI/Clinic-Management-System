package com.clinic.controller;

import com.clinic.dto.request.RecordConsentRequest;
import com.clinic.dto.response.PatientConsentResponse;
import com.clinic.payload.ApiResponse;
import com.clinic.security.CustomUserDetails;
import com.clinic.service.PatientConsentService;
import com.clinic.util.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients/{patientId}/consents")
@RequiredArgsConstructor
public class PatientConsentController {

    private final PatientConsentService consentService;
    private final ClientIpResolver clientIpResolver;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'STAFF')")
    public ResponseEntity<ApiResponse<PatientConsentResponse>> recordConsent(
            @PathVariable UUID patientId,
            @Valid @RequestBody RecordConsentRequest request,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        PatientConsentResponse response = consentService.recordConsent(
                patientId,
                request,
                principal.getId(),
                principal.getUsername(),
                clientIpResolver.resolveClientIp(httpRequest)
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Consent recorded successfully", response));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'STAFF')")
    public ResponseEntity<ApiResponse<List<PatientConsentResponse>>> getHistory(
            @PathVariable UUID patientId,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "History loaded successfully",
                consentService.getConsentHistory(
                        patientId,
                        principal.getId(),
                        principal.getUsername(),
                        clientIpResolver.resolveClientIp(httpRequest)
                )
        ));
    }

    @GetMapping("/current")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'STAFF')")
    public ResponseEntity<ApiResponse<List<PatientConsentResponse>>> getCurrentConsents(
            @PathVariable UUID patientId,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Consent loaded successfully",
                consentService.getCurrentConsents(
                        patientId,
                        principal.getId(),
                        principal.getUsername(),
                        clientIpResolver.resolveClientIp(httpRequest)
                )
        ));
    }
}