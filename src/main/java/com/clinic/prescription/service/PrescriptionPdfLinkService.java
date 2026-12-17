package com.clinic.prescription.service;

import com.clinic.common.time.TimeProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PrescriptionPdfLinkService {

    private final TimeProvider timeProvider;

    @Value("${app.prescription.pdf.signing-secret}")
    private String signingSecret;

    @Value("${app.prescription.pdf.token-validity-hours:48}")
    private long validityHours;

    @Value("${app.twilio.public-base-url}")
    private String publicBaseUrl;

    public String createUrl(UUID prescriptionId) {
        long expires = timeProvider.now()
                .plusSeconds(validityHours * 3600)
                .getEpochSecond();

        String signature = sign(prescriptionId, expires);

        return publicBaseUrl.replaceAll("/+$", "")
                + "/public/prescriptions/" + prescriptionId
                + "/pdf?expires=" + expires
                + "&signature=" + signature;
    }

    public boolean isValid(
            UUID prescriptionId,
            long expires,
            String signature
    ) {
        if (expires <= timeProvider.now().getEpochSecond()) {
            return false;
        }

        String expected = sign(prescriptionId, expires);

        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
        );
    }

    private String sign(UUID id, long expires) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(new SecretKeySpec(
                    signingSecret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            ));

            byte[] hash = mac.doFinal(
                    (id + ":" + expires).getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(hash);

        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Could not sign prescription PDF URL", ex
            );
        }
    }
}