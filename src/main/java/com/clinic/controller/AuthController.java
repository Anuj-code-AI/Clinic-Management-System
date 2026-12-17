package com.clinic.controller;

import com.clinic.dto.request.LoginRequest;
import com.clinic.dto.response.AuthResponse;
import com.clinic.dto.response.CurrentUserResponse;
import com.clinic.payload.ApiResponse;
import com.clinic.security.CustomUserDetails;
import com.clinic.security.RefreshCookieFactory;
import com.clinic.service.AuthService;
import com.clinic.util.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Validated
public class AuthController {

 private final AuthService authService;
 private final RefreshCookieFactory refreshCookieFactory;
 private final ClientIpResolver clientIpResolver;

 @PostMapping("/login")
 public ResponseEntity<ApiResponse<AuthResponse>> login(
         @Valid @RequestBody LoginRequest request,
         HttpServletRequest httpRequest
 ) {
  AuthService.TokenResult result = authService.login(
          request.username(),
          request.password(),
          getClientIp(httpRequest)
  );

  return tokenResponse("Login successful", result);
 }

 @PostMapping("/refresh")
 public ResponseEntity<ApiResponse<AuthResponse>> refresh(
         @CookieValue(
                 name = "refreshToken",
                 required = false
         ) String refreshToken,
         HttpServletRequest httpRequest
 ) {
  AuthService.TokenResult result = authService.refresh(
          refreshToken,
          getClientIp(httpRequest)
  );

  return tokenResponse("Token refreshed successfully", result);
 }

 @PostMapping("/logout")
 public ResponseEntity<ApiResponse<Void>> logout(
         @CookieValue(
                 name = "refreshToken",
                 required = false
         ) String refreshToken,
         HttpServletRequest httpRequest
 ) {
  authService.logout(
          refreshToken,
          getClientIp(httpRequest)
  );

  return ResponseEntity.ok()
          .header(
                  HttpHeaders.SET_COOKIE,
                  refreshCookieFactory.clear().toString()
          )
          .body(ApiResponse.success("Logout successful", null));
 }

 @GetMapping("/me")
 @PreAuthorize("isAuthenticated()")
 public ResponseEntity<ApiResponse<CurrentUserResponse>> me(
         @AuthenticationPrincipal CustomUserDetails currentUser
 ) {
  CurrentUserResponse response = new CurrentUserResponse(
          currentUser.getId(),
          currentUser.getUsername(),
          currentUser.getEmail(),
          currentUser.getRole().name()
  );

  return ResponseEntity.ok(
          ApiResponse.success("Current user retrieved", response)
  );
 }

 private ResponseEntity<ApiResponse<AuthResponse>> tokenResponse(
         String message,
         AuthService.TokenResult result
 ) {
  AuthResponse response = new AuthResponse(
          result.accessToken(),
          result.expiresAt(),
          result.username(),
          result.role()
  );

  return ResponseEntity.ok()
          .header(
                  HttpHeaders.SET_COOKIE,
                  refreshCookieFactory.create(result.refreshToken()).toString()
          )
          .body(ApiResponse.success(message, response));
 }

 private String getClientIp(HttpServletRequest request) {
  return clientIpResolver.resolveClientIp(request);
 }
}
