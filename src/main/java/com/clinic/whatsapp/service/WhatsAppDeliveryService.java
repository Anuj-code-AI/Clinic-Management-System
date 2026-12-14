package com.clinic.whatsapp.service;

import com.clinic.whatsapp.gateway.WhatsAppGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URI;

@Service
@RequiredArgsConstructor
public class WhatsAppDeliveryService {

    private final WhatsAppGateway gateway;

    public WhatsAppGateway.TwilioSendResult sendText(
            String phone,
            String message
    ) {
        return gateway.sendText(phone, message);
    }

    public WhatsAppGateway.TwilioSendResult sendMedia(
            String phone,
            String message,
            URI mediaUrl
    ) {
        return gateway.sendMedia(phone, message, mediaUrl);
    }
}
