package com.clinic.notification.sse;

import com.clinic.common.time.TimeProvider;
import com.clinic.model.enums.Role;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ClinicSseService {

    private final SseConnectionRegistry registry;
    private final SseProperties properties;
    private final TimeProvider timeProvider;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    /**
     * Publishes through Redis Pub/Sub so every application instance can deliver
     * the event to the emitters connected to that instance.
     */
    public void publish(SseEventType type, UUID resourceId, Set<Role> recipients) {
        SseEvent event = new SseEvent(
                UUID.randomUUID(), type, resourceId, timeProvider.now()
        );

        try {
            String payload = objectMapper.writeValueAsString(
                    new SseBroadcast(event, recipients)
            );
            redis.convertAndSend(SseRedisConfiguration.CHANNEL, payload);
        } catch (JsonProcessingException exception) {
            log.error("Could not serialize clinic SSE event {}", type, exception);
        } catch (RuntimeException exception) {
            // The business transaction is already committed. Do not make a
            // successful REST operation appear to have failed because Pub/Sub
            // was temporarily unavailable. Clients resync from REST on reconnect.
            log.error("Could not publish clinic SSE event {} to Redis", type, exception);
        }
    }

    public void deliverLocally(SseBroadcast broadcast) {
        for (Role role : broadcast.recipients()) {
            for (SseEmitter emitter : registry.getConnections(role)) {
                try {
                    emitter.send(SseEmitter.event()
                            .id(broadcast.event().eventId().toString())
                            .name(broadcast.event().type().name())
                            .data(broadcast.event()));
                } catch (IOException | IllegalStateException exception) {
                    registry.remove(role, emitter);
                    try {
                        emitter.completeWithError(exception);
                    } catch (IllegalStateException ignored) {
                        log.debug("SSE emitter already completed");
                    }
                }
            }
        }
    }

    public void heartbeat() {
        for (Role role : Set.of(Role.DOCTOR, Role.STAFF)) {
            for (SseEmitter emitter : registry.getConnections(role)) {
                try {
                    emitter.send(SseEmitter.event().comment("heartbeat"));
                } catch (IOException | IllegalStateException exception) {
                    registry.remove(role, emitter);
                    try {
                        emitter.completeWithError(exception);
                    } catch (IllegalStateException ignored) {
                        log.debug("SSE emitter already completed");
                    }
                }
            }
        }
    }

    @Scheduled(fixedDelayString = "${app.sse.heartbeat-interval-ms:25000}")
    public void scheduledHeartbeat() {
        heartbeat();
    }

    public long timeoutMs() {
        return properties.getTimeoutMs();
    }

    public int maxConnectionsPerRole() {
        return properties.getMaxConnectionsPerRole();
    }
}
