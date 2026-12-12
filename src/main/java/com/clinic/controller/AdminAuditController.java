package com.clinic.controller;

import com.clinic.model.entity.AuditLog;
import com.clinic.payload.ApiResponse;
import com.clinic.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/v1/admin/audit-logs")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminAuditController {

  private final AuditLogRepository repo;

  @GetMapping
  ResponseEntity<ApiResponse<Page<AuditLog>>> list(
          @PageableDefault(
                  size=50,sort="createdAt",
                  direction=Sort.Direction.DESC
          ) Pageable p
  ) {
   return ResponseEntity.ok(
           ApiResponse.success(
                   "Audit logs retrieved",
                   repo.findAll(p)));
  }
}