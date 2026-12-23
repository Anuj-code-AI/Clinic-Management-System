package com.clinic.notification.sse;

import com.clinic.model.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SseAfterCommitPublisher {

    private final ClinicSseService clinicSseService;

    public void publish(
            SseEventType type,
            UUID resourceId,
            Set<Role> recipients
    ) {
        Runnable action = () -> clinicSseService.publish(type, resourceId, recipients);

        if (TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            action.run();
                        }
                    }
            );
        } else {
            action.run();
        }
    }
}
