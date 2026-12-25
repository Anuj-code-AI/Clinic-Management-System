package com.clinic.notification.sse;

import com.clinic.model.enums.Role;
import com.clinic.security.CustomUserDetails;
import com.clinic.audit.service.AuditLogService;
import com.clinic.util.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@RestController
@RequestMapping("/api/v1/events")
@RequiredArgsConstructor
public class SseController {

    private final SseConnectionRegistry registry;
    private final ClinicSseService clinicSseService;
    private final AuditLogService auditLogService;
    private final ClientIpResolver clientIpResolver;

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> subscribe(
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest request
    ) {
        if (principal == null
                || (principal.getRole() != Role.DOCTOR && principal.getRole() != Role.STAFF)) {
            throw new AccessDeniedException("Only doctor and staff can subscribe to clinic events");
        }

        Role role = principal.getRole();
        SseEmitter emitter = new SseEmitter(clinicSseService.timeoutMs());
        if (!registry.register(role, emitter, clinicSseService.maxConnectionsPerRole())) {
            emitter.complete();
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "SSE connection limit reached"
            );
        }

        String ipAddress = clientIpResolver.resolveClientIp(request);
        auditLogService.recordSecurityEvent(
                principal.getId(),
                principal.getUsername(),
                "SSE_CONNECTED",
                "SSE_STREAM",
                role.name(),
                ipAddress,
                "Authenticated user opened clinic event stream"
        );

        AtomicBoolean disconnectedAuditWritten = new AtomicBoolean(false);
        Runnable auditDisconnect = () -> {
            if (disconnectedAuditWritten.compareAndSet(false, true)) {
                try {
                    auditLogService.recordSecurityEvent(
                            principal.getId(),
                            principal.getUsername(),
                            "SSE_DISCONNECTED",
                            "SSE_STREAM",
                            role.name(),
                            ipAddress,
                            "Clinic event stream closed"
                    );
                } catch (RuntimeException ignored) {
                    // Disconnect callbacks must not destabilize servlet container threads.
                }
            }
        };
        emitter.onCompletion(auditDisconnect);
        emitter.onTimeout(auditDisconnect);
        emitter.onError(error -> auditDisconnect.run());

        try {
            emitter.send(SseEmitter.event()
                    .name("RESYNC_REQUIRED")
                    .id(UUID.randomUUID().toString())
                    .data("Fetch the current queue and dashboard state from REST APIs"));
        } catch (Exception exception) {
            registry.remove(role, emitter);
            emitter.completeWithError(exception);
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-transform")
                .header("X-Accel-Buffering", "no")
                .body(emitter);
    }
}
