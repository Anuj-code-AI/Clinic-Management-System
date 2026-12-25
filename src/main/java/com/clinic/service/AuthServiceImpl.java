package com.clinic.service;

import com.clinic.audit.service.AuditLogService;
import com.clinic.common.time.TimeProvider;
import com.clinic.exception.exceptions.ApiException;
import com.clinic.exception.exceptions.AuthenticationException;
import com.clinic.model.entity.RefreshToken;
import com.clinic.model.entity.User;
import com.clinic.repository.UserRepository;
import com.clinic.security.CustomUserDetails;
import com.clinic.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository users;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;
    private final AuditLogService auditLogService;
    private final TimeProvider timeProvider;

    @Value("${app.jwt.access-token-minutes:10}")
    private long accessTokenMinutes;

    @Override
    public TokenResult login(
            String username,
            String password,
            String ipAddress
    ) {
        String login = username.trim();

        final Authentication authentication;

        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(login, password)
            );
        } catch (AuthenticationException ex) {

            auditLogService.recordSecurityEvent(
                    null,
                    login,
                    "LOGIN_FAILED",
                    "USER",
                    null,
                    ipAddress,
                    "Authentication failed"
            );

            throw invalidCredentials();
        }

        if (!(authentication.getPrincipal() instanceof CustomUserDetails principal)) {
            throw invalidCredentials();
        }

        User user = users.findById(principal.getId())
                .filter(User::isActive)
                .orElseThrow(this::invalidCredentials);

        String accessToken = jwtUtil.generateAccessToken(user.getId());
        String refreshToken = refreshTokenService.issue(user, ipAddress);

        auditLogService.recordSecurityEvent(
                user.getId(),
                user.getUsername(),
                "LOGIN_SUCCESS",
                "USER",
                user.getId().toString(),
                ipAddress,
                "User authenticated successfully"
        );

        return createResult(user, accessToken, refreshToken);
    }

    @Override
    @Transactional
    public TokenResult refresh(
            String rawRefreshToken,
            String ipAddress
    ) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw invalidRefreshToken();
        }

        // Rotation revokes the old token and persists a replacement.
        String replacementToken = refreshTokenService.rotate(
                rawRefreshToken,
                ipAddress
        );

        RefreshToken replacement = refreshTokenService.validate(replacementToken);
        User user = replacement.getUser();

        if (!user.isActive()) {
            throw invalidRefreshToken();
        }

        auditLogService.recordSecurityEvent(
                user.getId(),
                user.getUsername(),
                "TOKEN_REFRESHED",
                "USER",
                user.getId().toString(),
                ipAddress,
                "Refresh token rotated and access token issued"
        );

        String accessToken = jwtUtil.generateAccessToken(user.getId());

        return createResult(user, accessToken, replacementToken);
    }

    @Override
    @Transactional
    public void logout(
            String rawRefreshToken,
            String ipAddress
    ) {
        // Logout is idempotent: an absent or already-invalid cookie
        // should not prevent the client from clearing it.
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }

        try {
            RefreshToken token = refreshTokenService.validate(rawRefreshToken);
            User user = token.getUser();

            refreshTokenService.revoke(token, ipAddress);

            auditLogService.recordSecurityEvent(
                    user.getId(),
                    user.getUsername(),
                    "LOGOUT",
                    "USER",
                    user.getId().toString(),
                    ipAddress,
                    "User logged out"
            );

        } catch (ApiException ex) {
            // Invalid, expired, or revoked token: nothing remains to revoke.
            // The controller still clears the cookie.
        }
    }

    private TokenResult createResult(
            User user,
            String accessToken,
            String refreshToken
    ) {
        Instant expiresAt = timeProvider.now()
                .plus(accessTokenMinutes, ChronoUnit.MINUTES);

        return new TokenResult(
                accessToken,
                refreshToken,
                expiresAt,
                user.getUsername(),
                user.getRole().name()
        );
    }

    private ApiException invalidCredentials() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS",
                "Username or password is incorrect"
        );
    }

    private ApiException invalidRefreshToken() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_REFRESH_TOKEN",
                "Refresh token is invalid, expired, or revoked"
        );
    }
}
