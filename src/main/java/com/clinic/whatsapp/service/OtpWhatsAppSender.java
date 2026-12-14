
package com.clinic.whatsapp.service;

import com.clinic.whatsapp.config.WhatsAppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OtpWhatsAppSender {

    private final WhatsAppDeliveryService deliveryService;
    private final WhatsAppProperties properties;

    public void sendBookingOtp(String phone, String otp) {

        if (otp == null || !otp.matches("\\d{8}")) {
            throw new IllegalArgumentException("Invalid OTP format");
        }

        String clinicName = properties.clinicName() == null
                || properties.clinicName().isBlank()
                ? "Clinic"
                : properties.clinicName().trim();

        String message = """
                %s appointment verification

                Your verification code is: %s

                This code expires in 5 minutes.
                Enter it only on the official clinic website.

                Never share this code with anyone. It is not a bank OTP, UPI PIN, or payment authorization code.
                """.formatted(clinicName, otp);

        deliveryService.sendText(phone, message);
    }
}

