package com.clinic.outbox.service;

import java.util.UUID;

public interface PrescriptionDeliveryOutboxService {

    void enqueue(
            UUID prescriptionId,
            UUID patientId,
            String recipientPhone
    );
}
