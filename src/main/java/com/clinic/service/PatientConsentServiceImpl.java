package com.clinic.service;

import com.clinic.audit.service.AuditLogService;
import com.clinic.dto.request.RecordConsentRequest;
import com.clinic.dto.response.PatientConsentResponse;
import com.clinic.exception.exceptions.BusinessException;
import com.clinic.exception.exceptions.ResourceNotFoundException;
import com.clinic.mapper.PatientConsentMapper;
import com.clinic.model.entity.Patient;
import com.clinic.model.entity.PatientConsent;
import com.clinic.model.enums.ConsentType;
import com.clinic.repository.PatientConsentRepository;
import com.clinic.repository.PatientRepository;
import com.clinic.util.PatientAuditActions;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class PatientConsentServiceImpl implements PatientConsentService {

    private final PatientRepository patientRepository;
    private final PatientConsentRepository consentRepository;
    private final AuditLogService auditLogService;
    private final PatientConsentMapper consentMapper;

    @Override
    public PatientConsentResponse recordConsent(
            UUID patientId,
            RecordConsentRequest request,
            UUID actorId,
            String actorUsername,
            String ipAddress
    ) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Patient not found"));

        if (!patient.isActive()) {
            throw new BusinessException(
                    "Cannot record consent for an inactive patient"
            );
        }

        ConsentType type = request.consentType();

        var latest = consentRepository
                .findFirstByPatient_IdAndConsentTypeOrderByRecordedAtDesc(
                        patientId, type
                );

        // Avoid creating duplicate consecutive events.
        if (latest.isPresent()
                && latest.get().isGranted() == request.granted()) {
            throw new BusinessException(
                    "Patient already has this consent state"
            );
        }

        PatientConsent consent = PatientConsent.create(
                patient,
                request.consentType(),
                request.granted(),
                actorId
        );


        PatientConsent saved = consentRepository.save(consent);

        String action = request.granted()
                ? PatientAuditActions.CONSENT_GRANTED
                : PatientAuditActions.CONSENT_WITHDRAWN;

        auditLogService.recordBusinessEvent(
                actorId, actorUsername,
                action, "PATIENT_CONSENT",
                saved.getId().toString(),
                ipAddress,
                "Consent event recorded; type=" + type
        );

        return consentMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PatientConsentResponse> getConsentHistory(
            UUID patientId,
            UUID actorId,
            String actorUsername,
            String ipAddress
    ) {
        ensurePatientExists(patientId);

        auditLogService.recordSecurityEvent(
                actorId, actorUsername,
                PatientAuditActions.CONSENT_HISTORY_VIEWED,
                "PATIENT", patientId.toString(),
                ipAddress, "Patient consent history viewed"
        );

        return consentRepository
                .findAllByPatient_IdOrderByRecordedAtDesc(patientId)
                .stream()
                .map(consentMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PatientConsentResponse> getCurrentConsents(
            UUID patientId,
            UUID actorId,
            String actorUsername,
            String ipAddress
    ) {
        ensurePatientExists(patientId);

        List<PatientConsentResponse> currentConsents = Arrays.stream(ConsentType.values())
                .map(type -> consentRepository
                        .findFirstByPatient_IdAndConsentTypeOrderByRecordedAtDesc(
                                patientId, type
                        )
                        .map(consentMapper::toResponse)
                        .orElse(null))
                .filter(Objects::nonNull)
                .toList();

        auditLogService.recordSecurityEvent(
                actorId,
                null,
                "CURRENT_CONSENTS_VIEWED", // match your action constant/name if defined
                "PATIENT",
                patientId.toString(),
                ipAddress,
                "Patient current consents viewed"
        );

        return currentConsents;
    }

    private void ensurePatientExists(UUID patientId) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient not found");
        }
    }
}
