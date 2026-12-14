package com.clinic.whatsapp.webhook;

import com.clinic.outbox.service.PrescriptionDeliveryResultService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WhatsAppWebhookService {

    private final PrescriptionDeliveryResultService resultService;

    public void processStatus(
            String messageSid,
            String messageStatus,
            String errorCode
    ) {
        if (messageSid == null || messageSid.isBlank()
                || messageStatus == null || messageStatus.isBlank()) {
            return;
        }

        switch (messageStatus.toLowerCase()) {
            case "delivered" ->
                    resultService.markDelivered(messageSid);

            case "failed", "undelivered" ->
                    resultService.markUndelivered(
                            messageSid,
                            errorCode == null ? messageStatus : errorCode
                    );

            default -> {
                // queued, accepted, sending, sent:
                // remain SUBMITTED until a terminal status arrives.
            }
        }
    }
}