package com.clinic.prescription.controller;

import com.clinic.payload.ApiResponse;
import com.clinic.prescription.dto.response.PrescriptionResponse;
import com.clinic.prescription.service.PrescriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients/{patientId}/prescriptions")
@RequiredArgsConstructor
@PreAuthorize("hasRole('DOCTOR')")
public class PatientPrescriptionController {

    private final PrescriptionService prescriptionService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<PrescriptionResponse>>> getPatientPrescriptions(
            @PathVariable UUID patientId,
            @PageableDefault(
                    size = 20,
                    sort = "prescribedAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Patient prescriptions retrieved",
                        prescriptionService.getByPatientId(patientId, pageable)
                )
        );
    }
}
