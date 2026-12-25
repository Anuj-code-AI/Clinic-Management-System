package com.clinic.prescription.service;

import com.clinic.prescription.dto.request.AddPrescriptionItemRequest;
import com.clinic.prescription.dto.request.CreatePrescriptionRequest;
import com.clinic.prescription.dto.request.UpdatePrescriptionDraftRequest;
import com.clinic.prescription.dto.response.PrescriptionResponse;
import com.clinic.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface PrescriptionService {

    PrescriptionResponse create(
            CreatePrescriptionRequest request,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    );

    PrescriptionResponse getById(UUID id);

    PrescriptionResponse updateDraftMetadata(UUID prescriptionId, UpdatePrescriptionDraftRequest request,
            CustomUserDetails principal, HttpServletRequest httpRequest);

    PrescriptionResponse getByQueueEntryId(UUID queueEntryId);

    Page<PrescriptionResponse> getByPatientId(UUID patientId, Pageable pageable);

    PrescriptionResponse addItem(
            UUID prescriptionId,
            AddPrescriptionItemRequest request,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    );

    PrescriptionResponse removeItem(
            UUID prescriptionId,
            UUID itemId,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    );

    PrescriptionResponse finalizePrescription(
            UUID prescriptionId,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    );

    PrescriptionResponse voidPrescription(
            UUID prescriptionId,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    );

    void requestWhatsAppDelivery(
            UUID prescriptionId,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    );
}