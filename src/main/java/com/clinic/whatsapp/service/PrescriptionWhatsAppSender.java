
package com.clinic.whatsapp.service;

import com.clinic.whatsapp.config.WhatsAppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URI;

@Service
@RequiredArgsConstructor
public class PrescriptionWhatsAppSender {

    private final WhatsAppDeliveryService deliveryService;
    private final WhatsAppProperties properties;

    public void sendPrescription(
            String phone,
            String patientName,
            URI pdfUrl
    ) {
        String clinicName = properties.clinicName() == null
                || properties.clinicName().isBlank()
                ? "Clinic"
                : properties.clinicName().trim();

        String safeName = patientName == null || patientName.isBlank()
                ? "Patient"
                : patientName.trim();

        String message = """
                Hello %s,

                Your prescription from %s is ready.
                Please find the prescription PDF attached.

                Regards,
                %s
                """.formatted(safeName, clinicName, clinicName);

        deliveryService.sendMedia(phone, message, pdfUrl);
    }
}
