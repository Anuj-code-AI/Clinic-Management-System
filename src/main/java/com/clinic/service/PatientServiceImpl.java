package com.clinic.service;

import com.clinic.dto.request.CreatePatientRequest;
import com.clinic.dto.response.PatientResponse;
import com.clinic.dto.response.PatientSummaryResponse;
import com.clinic.dto.update.UpdatePatientRequest;
import com.clinic.exception.exceptions.BusinessException;
import com.clinic.exception.exceptions.ResourceNotFoundException;
import com.clinic.mapper.PatientMapper;
import com.clinic.model.entity.Patient;
import com.clinic.repository.PatientRepository;
import com.clinic.util.PatientAuditActions;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class PatientServiceImpl implements PatientService {

    private final PatientRepository patientRepository;
    private final AuditLogService auditLogService;
    private final PatientMapper patientMapper;

    @Override
    public PatientResponse createPatient(
            CreatePatientRequest request,
            UUID actorId,
            String ipAddress
    ) {
        Patient patient = Patient.create(
                request.fullName().trim(),
                request.phone().trim(),
                request.email(),
                request.dateOfBirth(),
                request.gender(),
                request.address()
        );

        Patient saved = patientRepository.save(patient);

        auditLogService.recordBusinessEvent(
                actorId, null,
                PatientAuditActions.PATIENT_CREATED,
                "PATIENT", saved.getId().toString(),
                ipAddress, "Patient record created"
        );

        return patientMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PatientResponse getPatient(
            UUID patientId,
            UUID actorId,
            String ipAddress
    ) {
        Patient patient = getPatientOrThrow(patientId);

        auditLogService.recordSecurityEvent(
                actorId, null,
                PatientAuditActions.PATIENT_VIEWED,
                "PATIENT", patientId.toString(),
                ipAddress, "Patient record viewed"
        );

        return patientMapper.toResponse(patient);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PatientSummaryResponse> searchPatients(
            String search,
            Boolean active,
            Pageable pageable,
            UUID actorId,
            String ipAddress
    ) {
        String normalizedSearch =
                search == null || search.isBlank()
                        ? null
                        : search.trim();

        Page<Patient> patients =
                patientRepository.searchPatients(
                        normalizedSearch,
                        active,
                        pageable
                );

        auditLogService.recordSecurityEvent(
                actorId, null,
                PatientAuditActions.PATIENT_SEARCHED,
                "PATIENT", null,
                ipAddress, "Patient records searched"
        );

        return patients.map(patientMapper::toSummaryResponse);
    }

    @Override
    public PatientResponse updatePatient(
            UUID patientId,
            UpdatePatientRequest request,
            UUID actorId,
            String ipAddress
    ) {
        Patient patient = getPatientOrThrow(patientId);

        if (!patient.isActive()) {
            throw new BusinessException("Inactive patient cannot be updated");
        }

        patient.setFullName(request.fullName().trim());
        patient.setPhone(request.phone().trim());
        patient.setEmail(request.email());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setGender(request.gender());
        patient.setAddress(request.address());

        Patient saved = patientRepository.save(patient);

        auditLogService.recordBusinessEvent(
                actorId, null,
                PatientAuditActions.PATIENT_UPDATED,
                "PATIENT", patientId.toString(),
                ipAddress, "Patient details updated"
        );

        return patientMapper.toResponse(saved);
    }

    @Override
    public void deactivatePatient(
            UUID patientId,
            UUID actorId,
            String ipAddress
    ) {
        Patient patient = getPatientOrThrow(patientId);

        if (!patient.isActive()) {
            throw new BusinessException("Patient is already inactive");
        }

        patient.setActive(false);
        patientRepository.save(patient);

        auditLogService.recordBusinessEvent(
                actorId, null,
                PatientAuditActions.PATIENT_DEACTIVATED,
                "PATIENT", patientId.toString(),
                ipAddress, "Patient deactivated"
        );
    }

    @Override
    public void activatePatient(
            UUID patientId,
            UUID actorId,
            String ipAddress
    ) {
        Patient patient = getPatientOrThrow(patientId);

        if (patient.isActive()) {
            throw new BusinessException("Patient is already active");
        }

        patient.setActive(true);
        patientRepository.save(patient);

        auditLogService.recordBusinessEvent(
                actorId, null,
                PatientAuditActions.PATIENT_ACTIVATED,
                "PATIENT", patientId.toString(),
                ipAddress, "Patient activated"
        );
    }

    private Patient getPatientOrThrow(UUID patientId) {
        return patientRepository.findById(patientId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Patient not found"));
    }
}
