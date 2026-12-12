package com.clinic.exception;

import com.clinic.exception.exceptions.ApiException;
import com.clinic.payload.ApiResponse;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(ApiException.class)
  public ResponseEntity<ApiResponse<Void>> handleApiException(ApiException e) {
    return ResponseEntity.status(e.status())
            .body(ApiResponse.error(e.getMessage(), e.code(), null));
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
}