
package com.clinic.audit.service;

import java.util.UUID;

public interface AuditLogService {

    void recordBusinessEvent(
            UUID actorUserId,
            String actorUsername,
            String action,
            String entityType,
            String entityId,
            String ipAddress,
            String details
    );

    void recordSecurityEvent(
            UUID actorUserId,
            String actorUsername,
            String action,
            String entityType,
            String entityId,
            String ipAddress,
            String details
    );
}
