
package com.clinic.otp.service;

import com.clinic.otp.config.OtpProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
@RequiredArgsConstructor
public class OtpHashService {

    private final OtpProperties properties;

    public String hash(String phone, String otp) {
        try {
            byte[] secret = properties.hmacSecret()
                    .getBytes(StandardCharsets.UTF_8);

            if (secret.length < 32) {
                throw new IllegalStateException(
                        "OTP HMAC secret must contain at least 32 bytes"
                );
            }

            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));

            byte[] result = mac.doFinal(
                    (phone + ":" + otp).getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(result);

        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("OTP hashing failed");
        }
    }

    public boolean matches(String phone, String otp, String expectedHash) {
        if (expectedHash == null) {
            return false;
        }

        byte[] actual = hash(phone, otp)
                .getBytes(StandardCharsets.UTF_8);

        byte[] expected = expectedHash
                .getBytes(StandardCharsets.UTF_8);

        return MessageDigest.isEqual(actual, expected);
    }
}
