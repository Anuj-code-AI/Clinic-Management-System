package com.clinic.notification.sse;

import com.clinic.model.enums.Role;

import java.util.Set;

public record SseBroadcast(SseEvent event, Set<Role> recipients) {
}
