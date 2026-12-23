package com.clinic.notification.sse;

import com.clinic.model.enums.Role;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SseConnectionRegistry {

    private final Map<Role, Set<SseEmitter>> connections = new ConcurrentHashMap<>();

    public SseConnectionRegistry() {
        connections.put(Role.DOCTOR, ConcurrentHashMap.newKeySet());
        connections.put(Role.STAFF, ConcurrentHashMap.newKeySet());
    }

    public synchronized boolean register(Role role, SseEmitter emitter, int maxConnections) {
        Set<SseEmitter> emitters = connections.get(role);
        if (emitters == null || emitters.size() >= maxConnections) {
            return false;
        }

        emitters.add(emitter);
        Runnable cleanup = () -> remove(role, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(error -> cleanup.run());
        return true;
    }

    public void remove(Role role, SseEmitter emitter) {
        Set<SseEmitter> emitters = connections.get(role);
        if (emitters != null) {
            emitters.remove(emitter);
        }
    }

    public Set<SseEmitter> getConnections(Role role) {
        Set<SseEmitter> emitters = connections.get(role);
        return emitters == null ? Set.of() : Set.copyOf(emitters);
    }

    public int count(Role role) {
        Set<SseEmitter> emitters = connections.get(role);
        return emitters == null ? 0 : emitters.size();
    }
}
