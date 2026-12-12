package com.clinic.repository;

import com.clinic.model.entity.PatientConsent;
import com.clinic.model.enums.ConsentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PatientConsentRepository
        extends JpaRepository<PatientConsent, UUID> {

    List<PatientConsent> findAllByPatient_IdOrderByRecordedAtDesc(
            UUID patientId
    );

    Optional<PatientConsent>
    findFirstByPatient_IdAndConsentTypeOrderByRecordedAtDesc(
            UUID patientId,
            ConsentType consentType
    );

    List<PatientConsent>
    findAllByPatient_IdAndConsentTypeOrderByRecordedAtDesc(
            UUID patientId,
            ConsentType consentType
    );
}
