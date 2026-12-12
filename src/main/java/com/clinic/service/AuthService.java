package com.clinic.service;

import java.time.Instant;

public interface AuthService {

 TokenResult login(
         String username,
         String password,
         String ipAddress
 );

 TokenResult refresh(
         String rawRefreshToken,
         String ipAddress
 );

 void logout(
         String rawRefreshToken,
         String ipAddress
 );

 record TokenResult(
         String accessToken,
         String refreshToken,
         Instant expiresAt,
         String username,
         String role
 ) {}
}
