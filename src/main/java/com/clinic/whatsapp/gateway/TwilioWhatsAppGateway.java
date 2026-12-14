package com.clinic.whatsapp.gateway;

import com.clinic.exception.exceptions.TwilioDeliveryException;
import com.clinic.util.WhatsAppPhoneNumber;
import com.clinic.whatsapp.config.WhatsAppProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;

import java.net.URI;
import java.util.List;

@Component
@RequiredArgsConstructor
public class TwilioWhatsAppGateway implements WhatsAppGateway {

    private final WhatsAppProperties properties;

    private volatile boolean initialized = false;

    @PostConstruct
    void initializeIfConfigured() {
        if (hasCredentials()) {
            initializeTwilio();
        }
    }

    @Override
    public TwilioSendResult sendText(String toE164, String body) {
        validateMessage(body);
        ensureConfigured();

        try {
            Message message = Message.creator(
                    new PhoneNumber("whatsapp:" +
                            WhatsAppPhoneNumber.normalize(toE164)),
                    new PhoneNumber(properties.whatsappFrom()),
                    body
            ).create();

            return toResult(message);

        } catch (Exception ex) {
            throw new TwilioDeliveryException(
                    "WhatsApp text message could not be submitted"
            );
        }
    }

    @Override
    public TwilioSendResult sendMedia(
            String toE164,
            String body,
            URI mediaUrl
    ) {
        validateMessage(body);
        validateMediaUrl(mediaUrl);
        ensureConfigured();

        try {
            Message message = Message.creator(
                            new PhoneNumber("whatsapp:" +
                                    WhatsAppPhoneNumber.normalize(toE164)),
                            new PhoneNumber(properties.whatsappFrom()),
                            body
                    )
                    .setMediaUrl(List.of(mediaUrl))
                    .setStatusCallback(URI.create(
                            properties.publicBaseUrl().replaceAll("/+$", "")
                                    + "/api/v1/webhooks/twilio/whatsapp"
                    ))
                    .create();

            return toResult(message);

        } catch (Exception ex) {
            throw new TwilioDeliveryException(
                    "WhatsApp media message could not be submitted"
            );
        }
    }

    private TwilioSendResult toResult(Message message) {
        return new TwilioSendResult(
                message.getSid(),
                message.getStatus() == null
                        ? null
                        : message.getStatus().toString()
        );
    }

    private void ensureConfigured() {
        if (!hasCredentials()
                || properties.whatsappFrom() == null
                || properties.whatsappFrom().isBlank()) {
            throw new TwilioDeliveryException(
                    "WhatsApp delivery is not configured"
            );
        }

        if (!initialized) {
            initializeTwilio();
        }
    }

    private boolean hasCredentials() {
        return properties.accountSid() != null
                && !properties.accountSid().isBlank()
                && properties.authToken() != null
                && !properties.authToken().isBlank();
    }

    private synchronized void initializeTwilio() {
        if (initialized) {
            return;
        }

        Twilio.init(
                properties.accountSid(),
                properties.authToken()
        );

        initialized = true;
    }

    private void validateMessage(String body) {
        if (body == null || body.isBlank()) {
            throw new IllegalArgumentException(
                    "WhatsApp message body is required"
            );
        }

        if (body.length() > 1600) {
            throw new IllegalArgumentException(
                    "WhatsApp message exceeds the allowed length"
            );
        }
    }

    private void validateMediaUrl(URI mediaUrl) {
        if (mediaUrl == null
                || !"https".equalsIgnoreCase(mediaUrl.getScheme())
                || mediaUrl.getHost() == null) {
            throw new IllegalArgumentException(
                    "Media URL must be a valid HTTPS URL"
            );
        }
    }
}
