package com.clinic.notification.sse;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.sse")
public class SseProperties {

    private long timeoutMs = 1_800_000L;
    private long heartbeatIntervalMs = 25_000L;
    private int maxConnectionsPerRole = 100;

    public long getTimeoutMs() { return timeoutMs; }
    public void setTimeoutMs(long timeoutMs) { this.timeoutMs = timeoutMs; }

    public long getHeartbeatIntervalMs() { return heartbeatIntervalMs; }
    public void setHeartbeatIntervalMs(long heartbeatIntervalMs) {
        this.heartbeatIntervalMs = heartbeatIntervalMs;
    }

    public int getMaxConnectionsPerRole() { return maxConnectionsPerRole; }
    public void setMaxConnectionsPerRole(int maxConnectionsPerRole) {
        this.maxConnectionsPerRole = maxConnectionsPerRole;
    }
}
