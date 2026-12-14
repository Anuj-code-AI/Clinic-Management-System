package com.clinic.outbox.service;

import com.clinic.outbox.dto.request.PrescriptionDeliveryJob;

import java.util.List;

public interface PrescriptionDeliveryClaimService {

    List<PrescriptionDeliveryJob> claimBatch(int batchSize);
}