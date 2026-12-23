package com.clinic.service;

import com.clinic.dto.request.RecordConsentRequest;
import com.clinic.dto.response.PatientConsentResponse;

import java.util.List;
import java.util.UUID;

public interface PatientConsentService {

    PatientConsentResponse recordConsent(
            UUID patientId,
            RecordConsentRequest request,
            UUID actorId,
            String actorUsername,
            String ipAddress
    );

    List<PatientConsentResponse> getConsentHistory(
            UUID patientId,
            UUID actorId,
            String actorUsername,
            String ipAddress
    );

    List<PatientConsentResponse> getCurrentConsents(
            UUID patientId,
            UUID actorId,
            String actorUsername,
            String ipAddress
    );
}
