package com.clinic.audit.controller;

import com.clinic.audit.dto.response.AuditLogResponse;
import com.clinic.exception.exceptions.ApiException;
import com.clinic.payload.ApiResponse;
import com.clinic.audit.repository.AuditLogRepository;
import com.clinic.audit.repository.AuditLogSpecs;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/audit-logs")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminAuditController {

    private static final Set<String> ALLOWED_SORTS = Set.of(
            "createdAt", "actorUsername", "action", "entityType", "entityId"
    );

    private final AuditLogRepository repo;

    @GetMapping
    ResponseEntity<ApiResponse<Page<AuditLogResponse>>> list(
            @RequestParam(name = "actorUsername", required = false) String actorUsername,
            @RequestParam(name = "actorUserId", required = false) UUID actorUserId,
            @RequestParam(name = "action", required = false) String action,
            @RequestParam(name = "entityType", required = false) String entityType,
            @RequestParam(name = "entityId", required = false) String entityId,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 50, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        if (from != null && to != null && !from.isBefore(to)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "from must be before to");
        }
        if (pageable.getPageSize() > 200) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PAGE_SIZE_TOO_LARGE", "Page size must not exceed 200");
        }

        String cleanActorUsername = clean(actorUsername);
        String cleanAction = clean(action);
        String cleanEntityType = clean(entityType);
        String cleanEntityId = clean(entityId);

        validateLength(cleanActorUsername, 60, "actorUsername");
        validateLength(cleanAction, 80, "action");
        validateLength(cleanEntityType, 80, "entityType");
        validateLength(cleanEntityId, 80, "entityId");

        Pageable safePageable = sanitizePageable(pageable);
        var spec = AuditLogSpecs.build(
                cleanActorUsername, actorUserId, cleanAction, cleanEntityType, cleanEntityId, from, to
        );

        Page<AuditLogResponse> page = repo.findAll(spec, safePageable).map(AuditLogResponse::from);
        return ResponseEntity.ok(ApiResponse.success("Audit logs retrieved", page));
    }

    private Pageable sanitizePageable(Pageable pageable) {
        Sort mappedSort = Sort.by(
                pageable.getSort().stream()
                        .filter(order -> ALLOWED_SORTS.contains(order.getProperty()))
                        .map(order -> new Sort.Order(order.getDirection(), order.getProperty()))
                        .toList()
        );
        Sort finalSort = mappedSort.isSorted()
                ? mappedSort
                : Sort.by(Sort.Direction.DESC, "createdAt");
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), finalSort);
    }

    private String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private void validateLength(String value, int max, String field) {
        if (value != null && value.length() > max) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "FILTER_TOO_LONG", field + " exceeds " + max + " characters");
        }
    }
}