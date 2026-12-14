package com.clinic.whatsapp.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.twilio")
public record WhatsAppProperties(
        String accountSid,
        String authToken,
        String whatsappFrom,
        String publicBaseUrl,
        boolean validateWebhookSignature,
        String clinicName
) {
}

