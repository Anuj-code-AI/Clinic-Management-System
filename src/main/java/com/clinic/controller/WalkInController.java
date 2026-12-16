package com.clinic.controller;

import com.clinic.dto.request.WalkInRequest;
import com.clinic.dto.response.WalkInResponse;
import com.clinic.payload.ApiResponse;
import com.clinic.security.CustomUserDetails;
import com.clinic.service.WalkInService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/walk-ins")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('DOCTOR', 'STAFF')")
public class WalkInController {

    private final WalkInService walkInService;

    @PostMapping
    public ResponseEntity<ApiResponse<WalkInResponse>> registerWalkIn(
            @Valid @RequestBody WalkInRequest request,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest httpRequest
    ) {

        WalkInResponse response = walkInService.registerWalkIn(
                request,
                principal,
                httpRequest
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Walk-in registered successfully", response));
    }
}