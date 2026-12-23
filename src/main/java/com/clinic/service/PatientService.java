package com.clinic.service;

import com.clinic.dto.request.CreatePatientRequest;
import com.clinic.dto.response.PatientResponse;
import com.clinic.dto.response.PatientSummaryResponse;
import com.clinic.dto.update.UpdatePatientRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface PatientService {

    PatientResponse createPatient(
            CreatePatientRequest request,
            UUID actorId,
            String actorUsername,
            String ipAddress
    );

    PatientResponse getPatient(
            UUID patientId,
            UUID actorId,
            String actorUsername,
            String ipAddress
    );

    Page<PatientSummaryResponse> searchPatients(
            String search,
            Boolean active,
            Pageable pageable,
            UUID actorId,
            String actorUsername,
            String ipAddress
    );

    PatientResponse updatePatient(
            UUID patientId,
            UpdatePatientRequest request,
            UUID actorId,
            String actorUsername,
            String ipAddress
    );

    void deactivatePatient(
            UUID patientId,
            UUID actorId,
            String actorUsername,
            String ipAddress
    );

    void activatePatient(
            UUID patientId,
            UUID actorId,
            String actorUsername,
            String ipAddress
    );
}