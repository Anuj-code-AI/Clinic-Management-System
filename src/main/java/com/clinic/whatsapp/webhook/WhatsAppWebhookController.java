package com.clinic.whatsapp.webhook;

import com.clinic.whatsapp.config.WhatsAppProperties;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import com.twilio.security.RequestValidator;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/webhooks/twilio")
@RequiredArgsConstructor
public class WhatsAppWebhookController {

    private final WhatsAppWebhookService webhookService;
    private final WhatsAppProperties properties;

    @PostMapping(
            value = "/whatsapp",
            consumes = "application/x-www-form-urlencoded"
    )
    public ResponseEntity<Void> receiveStatus(
            @RequestParam MultiValueMap<String, String> form,
            @RequestHeader(
                    value = "X-Twilio-Signature",
                    required = false
            ) String signature,
            HttpServletRequest request
    ) {
        validateSignature(form, signature, request);

        webhookService.processStatus(
                form.getFirst("MessageSid"),
                form.getFirst("MessageStatus"),
                form.getFirst("ErrorCode")
        );

        return ResponseEntity.ok().build();
    }

    private void validateSignature(
            MultiValueMap<String, String> form,
            String signature,
            HttpServletRequest request
    ) {
        if (!properties.validateWebhookSignature()) {
            return;
        }

        if (signature == null || signature.isBlank()) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "Missing Twilio signature"
            );
        }

        Map<String, String> parameters = new HashMap<>();
        form.forEach((key, values) -> {
            if (values != null && !values.isEmpty()) {
                parameters.put(key, values.get(0));
            }
        });

        String callbackUrl = properties.publicBaseUrl().replaceAll("/+$", "")
                + request.getRequestURI();

        RequestValidator validator =
                new RequestValidator(properties.authToken());

        if (!validator.validate(callbackUrl, parameters, signature)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "Invalid Twilio signature"
            );
        }
    }
}