package com.clinic.stock.controller;

import com.clinic.payload.ApiResponse;
import com.clinic.security.CustomUserDetails;
import com.clinic.stock.dto.StockDtos.*;
import com.clinic.stock.service.StockService;
import com.clinic.util.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/stock/items")
@RequiredArgsConstructor
public class StockController {

    private final StockService stock;
    private final ClientIpResolver ipResolver;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','DOCTOR','STAFF')")
    public ResponseEntity<ApiResponse<List<ItemResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success("Stock items retrieved", stock.list()));
    }

    @GetMapping("/low")
    @PreAuthorize("hasAnyRole('ADMIN','DOCTOR','STAFF')")
    public ResponseEntity<ApiResponse<List<ItemResponse>>> low() {
        return ResponseEntity.ok(ApiResponse.success("Low stock items retrieved", stock.lowStock()));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','DOCTOR','STAFF')")
    public ResponseEntity<ApiResponse<ItemResponse>> create(
            @Valid @RequestBody CreateItemRequest request,
            @AuthenticationPrincipal CustomUserDetails user,
            HttpServletRequest http) {
        ItemResponse created = stock.create(request, user, ipResolver.resolveClientIp(http));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Stock item created", created));
    }

    @PostMapping("/{id}/movements")
    @PreAuthorize("hasAnyRole('ADMIN','DOCTOR','STAFF')")
    public ResponseEntity<ApiResponse<MovementResponse>> move(
            @PathVariable UUID id,
            @Valid @RequestBody MovementRequest request,
            @AuthenticationPrincipal CustomUserDetails user,
            HttpServletRequest http) {
        MovementResponse m = stock.move(id, request, user, ipResolver.resolveClientIp(http));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Stock updated", m));
    }

    @PostMapping("/{id}/manual-dispense")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public ResponseEntity<ApiResponse<MovementResponse>> manualDispense(
            @PathVariable UUID id, @Valid @RequestBody ManualDispenseRequest request,
            @AuthenticationPrincipal CustomUserDetails user, HttpServletRequest http) {
        MovementResponse movement = stock.manualDispense(id, request, user, ipResolver.resolveClientIp(http));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Manual stock dispense recorded", movement));
    }

    @GetMapping("/{id}/movements")
    @PreAuthorize("hasAnyRole('ADMIN','DOCTOR','STAFF')")
    public ResponseEntity<ApiResponse<List<MovementResponse>>> history(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Stock history retrieved", stock.history(id)));
    }
}
