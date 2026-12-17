package com.clinic.util;

import com.clinic.common.time.TimeProvider;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtUtil {

    private static final String ISSUER = "clinic-management";
    private static final String TYPE_CLAIM = "token_type";

    private static final String ACCESS = "access";
    private static final String REFRESH = "refresh";

    private final SecretKey key;
    private final long accessTokenMinutes;
    private final long refreshTokenDays;
    private final TimeProvider timeProvider;

    public JwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-token-minutes:10}") long accessTokenMinutes,
            @Value("${app.jwt.refresh-token-days:14}") long refreshTokenDays,
            TimeProvider timeProvider
    ) {
        if (secret == null
                || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "APP_JWT_SECRET must contain at least 32 bytes"
            );
        }

        if (accessTokenMinutes <= 0 || refreshTokenDays <= 0) {
            throw new IllegalStateException(
                    "JWT expiration values must be positive"
            );
        }

        this.key = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        this.accessTokenMinutes = accessTokenMinutes;
        this.refreshTokenDays = refreshTokenDays;
        this.timeProvider = timeProvider;
    }

    public String generateAccessToken(UUID userId) {
        Instant now = timeProvider.now();

        return Jwts.builder()
                .setId(UUID.randomUUID().toString())
                .setSubject(userId.toString())
                .setIssuer(ISSUER)
                .claim(TYPE_CLAIM, ACCESS)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(
                        now.plus(Duration.ofMinutes(accessTokenMinutes))
                ))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public String generateRefreshToken(UUID userId) {
        Instant now = timeProvider.now();

        return Jwts.builder()
                .setId(UUID.randomUUID().toString())
                .setSubject(userId.toString())
                .setIssuer(ISSUER)
                .claim(TYPE_CLAIM, REFRESH)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(
                        now.plus(Duration.ofDays(refreshTokenDays))
                ))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims parseAccessToken(String token) {
        Claims claims = parse(token);

        if (claims == null
                || !ACCESS.equals(claims.get(TYPE_CLAIM, String.class))) {
            return null;
        }

        return claims;
    }

    public Claims parseRefreshToken(String token) {
        Claims claims = parse(token);

        if (claims == null
                || !REFRESH.equals(claims.get(TYPE_CLAIM, String.class))) {
            return null;
        }

        return claims;
    }

    public UUID userIdOf(Claims claims) {
        if (claims == null || claims.getSubject() == null) {
            return null;
        }

        try {
            return UUID.fromString(claims.getSubject());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public Instant refreshTokenExpiry() {
        return timeProvider.now().plus(Duration.ofDays(refreshTokenDays));
    }

    public Duration refreshTokenDuration() {
        return Duration.ofDays(refreshTokenDays);
    }

    private Claims parse(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }

        try {
            return Jwts.parserBuilder()
                    .setSigningKey(key)
                    .requireIssuer(ISSUER)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

        } catch (JwtException | IllegalArgumentException ex) {
            return null;
        }
    }
}
