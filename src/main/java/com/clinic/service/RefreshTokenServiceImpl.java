package com.clinic.service;

import com.clinic.audit.service.AuditLogService;
import com.clinic.common.time.TimeProvider;
import com.clinic.exception.exceptions.ApiException;
import com.clinic.model.entity.RefreshToken;
import com.clinic.model.entity.User;
import com.clinic.repository.RefreshTokenRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int TOKEN_BYTES = 48;

    private final RefreshTokenRepository refreshTokens;
    private final AuditLogService auditLogService;
    private final TimeProvider timeProvider;

    @Value("${app.jwt.refresh-token-days:14}")
    private long refreshTokenDays;

    @Transactional
    public String issue(User user, String ipAddress) {

        if (user == null || !user.isActive()) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_USER",
                    "Cannot issue a refresh token for this account"
            );
        }

        String rawToken = generateRawToken();

        RefreshToken savedToken = persistToken(user, rawToken);

        auditLogService.recordSecurityEvent(
                user.getId(),
                user.getUsername(),
                "REFRESH_TOKEN_ISSUED",
                "REFRESH_TOKEN",
                savedToken.getId().toString(),
                ipAddress,
                "Refresh token issued"
        );

        return rawToken;
    }


    @Override
    @Transactional
    public String rotate(String rawToken, String ipAddress) {

        RefreshToken oldToken = validateForUpdate(rawToken);
        User user = oldToken.getUser();

        // Revoke the previous token before issuing its replacement.
        oldToken.revoke();
        refreshTokens.save(oldToken);

        String newRawToken = generateRawToken();
        RefreshToken newToken = persistToken(user, newRawToken);

        auditLogService.recordSecurityEvent(
                user.getId(),
                user.getUsername(),
                "REFRESH_TOKEN_ROTATED",
                "REFRESH_TOKEN",
                newToken.getId().toString(),
                ipAddress,
                "Refresh token rotated; previous token ID: "
                        + oldToken.getId()
        );

        return newRawToken;
    }

    @Override
    public RefreshToken validate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw invalidRefreshToken();
        }

        RefreshToken token = refreshTokens.findByTokenHash(hash(rawToken))
                .orElseThrow(this::invalidRefreshToken);

        if (!token.usable() || !token.getUser().isActive()) {
            throw invalidRefreshToken();
        }

        return token;

    }

    @Override
    @Transactional
    public void revoke(RefreshToken token, String ipAddress) {

        if (token == null) {
            return;
        }

        if (!token.usable()) {
            return;
        }

        token.revoke();
        refreshTokens.save(token);

        User user = token.getUser();

        auditLogService.recordSecurityEvent(
                user.getId(),
                user.getUsername(),
                "REFRESH_TOKEN_REVOKED",
                "REFRESH_TOKEN",
                token.getId().toString(),
                ipAddress,
                "Refresh token revoked"
        );
    }

    private RefreshToken persistToken(User user, String rawToken) {

        RefreshToken token = RefreshToken.create(
                user,
                hash(rawToken),
                timeProvider.now().plus(refreshTokenDays, ChronoUnit.DAYS)
        );

        return refreshTokens.save(token);
    }

    private String generateRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            return HexFormat.of().formatHex(
                    digest.digest(rawToken.getBytes(StandardCharsets.UTF_8))
            );

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                    "SHA-256 is not available",
                    ex
            );
        }
    }

    private ApiException invalidRefreshToken() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_REFRESH_TOKEN",
                "Refresh token is invalid, expired, or revoked"
        );
    }

    private RefreshToken validateForUpdate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw invalidRefreshToken();
        }

        RefreshToken token = refreshTokens
                .findByTokenHashForUpdate(hash(rawToken))
                .orElseThrow(this::invalidRefreshToken);

        if (!token.usable() || !token.getUser().isActive()) {
            throw invalidRefreshToken();
        }

        return token;
    }
}
