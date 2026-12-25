package com.clinic.audit.service;

import com.clinic.model.entity.AuditLog;
import com.clinic.audit.repository.AuditLogRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogs;

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void recordBusinessEvent(
            UUID actorUserId,
            String actorUsername,
            String action,
            String entityType,
            String entityId,
            String ipAddress,
            String details
    ) {
        saveLog(
                actorUserId, actorUsername, action,
                entityType, entityId, ipAddress, details
        );
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSecurityEvent(
            UUID actorUserId,
            String actorUsername,
            String action,
            String entityType,
            String entityId,
            String ipAddress,
            String details
    ) {
        saveLog(
                actorUserId, actorUsername, action,
                entityType, entityId, ipAddress, details
        );
    }

    private void saveLog(
            UUID actorUserId,
            String actorUsername,
            String action,
            String entityType,
            String entityId,
            String ipAddress,
            String details
    ) {
        AuditLog log = AuditLog.builder()
                .actorUserId(actorUserId)
                .actorUsername(actorUsername)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .ipAddress(ipAddress)
                .details(details)
                .build();

        auditLogs.save(log);
    }
}