package com.clinic.outbox.service;

import com.clinic.outbox.dto.response.PrescriptionDeliveryStatusResponse;

import java.util.UUID;

public interface PrescriptionDeliveryStatusService {
    PrescriptionDeliveryStatusResponse getLatestStatus(UUID prescriptionId);
}