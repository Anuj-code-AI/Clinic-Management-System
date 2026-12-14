package com.clinic.outbox.service;

import java.util.UUID;

public interface PrescriptionDeliveryProcessor {

    String sendPrescription(
            UUID prescriptionId,
            UUID patientId,
            String recipientPhone
    );
}
