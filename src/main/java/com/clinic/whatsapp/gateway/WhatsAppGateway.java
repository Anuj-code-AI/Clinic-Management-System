
package com.clinic.whatsapp.gateway;

import java.net.URI;

public interface WhatsAppGateway {

    TwilioSendResult sendText(String toE164, String body);

    TwilioSendResult sendMedia(
            String toE164,
            String body,
            URI mediaUrl
    );

    record TwilioSendResult(String sid, String status) {
    }
}

