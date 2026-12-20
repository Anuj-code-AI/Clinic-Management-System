package com.clinic.exception;

import com.clinic.exception.exceptions.ApiException;
import com.clinic.payload.ApiResponse;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AccountExpiredException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(ApiException.class)
  public ResponseEntity<ApiResponse<Void>> handleApiException(ApiException e) {
    return ResponseEntity.status(e.status())
            .body(ApiResponse.error(e.getMessage(), e.code(), null));
  }

  @ExceptionHandler(DisabledException.class)
  public ResponseEntity<ApiResponse<Void>> handleDisabledUser(DisabledException e) {
    log.warn("Login attempt for disabled user: {}", e.getMessage());
    return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body(ApiResponse.error(
                    "Account is disabled. Please verify your account or contact support.",
                    "ACCOUNT_DISABLED",
                    null));
  }

  @ExceptionHandler(LockedException.class)
  public ResponseEntity<ApiResponse<Void>> handleLockedUser(LockedException e) {
    log.warn("Login attempt for locked user: {}", e.getMessage());
    return ResponseEntity.status(HttpStatus.LOCKED)
            .body(ApiResponse.error(
                    "Account is locked. Contact support or try again later.",
                    "ACCOUNT_LOCKED",
                    null));
  }

  @ExceptionHandler({BadCredentialsException.class, AccountExpiredException.class})
  public ResponseEntity<ApiResponse<Void>> handleAuthFailure(RuntimeException e) {
    log.warn("Authentication failed: {}", e.getClass().getSimpleName());
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(ApiResponse.error(
                    "Invalid email or password",
                    "INVALID_CREDENTIALS",
                    null));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException e) {
    Map<String, String> fieldErrors = e.getBindingResult()
            .getFieldErrors()
            .stream()
            .collect(Collectors.toMap(
                    err -> err.getField(),
                    err -> err.getDefaultMessage() == null ? "Invalid" : err.getDefaultMessage(),
                    (first, second) -> first
            ));

    return ResponseEntity.badRequest()
            .body(ApiResponse.error("Validation failed", "VALIDATION_ERROR", fieldErrors));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception e) {
    log.error("Unhandled application exception", e);
    return ResponseEntity.internalServerError()
            .body(ApiResponse.error("Unexpected server error", "INTERNAL_SERVER_ERROR", null));
  }

  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<ApiResponse<Void>> handleNoResource(NoResourceFoundException ex) {
    return ResponseEntity.notFound().build();
  }
}