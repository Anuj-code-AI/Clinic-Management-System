package com.clinic.security;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class RefreshCookieFactory {

    @Value("${app.jwt.refresh-token-days:14}")
    private long refreshTokenDays;

    @Value("${app.cookie.secure:true}")
    private boolean secure;

    @Value("${app.cookie.same-site:Strict}")
    private String sameSite;

    public ResponseCookie create(String token) {
        return ResponseCookie.from("refreshToken", token)
                .httpOnly(true)
                .secure(secure)
                .path("/api/v1/auth")
                .sameSite(sameSite)
                .maxAge(Duration.ofDays(refreshTokenDays))
                .build();
    }

    public ResponseCookie clear() {
        return ResponseCookie.from("refreshToken", "")
                .httpOnly(true)
                .secure(secure)
                .path("/api/v1/auth")
                .sameSite(sameSite)
                .maxAge(Duration.ZERO)
                .build();
    }
}
