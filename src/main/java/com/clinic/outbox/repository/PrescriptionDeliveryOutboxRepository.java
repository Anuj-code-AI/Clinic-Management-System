package com.clinic.outbox.repository;

import com.clinic.outbox.model.entity.PrescriptionDeliveryOutbox;
import com.clinic.outbox.model.enums.DeliveryStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PrescriptionDeliveryOutboxRepository
        extends JpaRepository<PrescriptionDeliveryOutbox, UUID> {

    @Query(value = """
    SELECT *
    FROM prescription_delivery_outbox
    WHERE (
        status = 'PENDING'
        AND next_attempt_at <= NOW()
    )
    OR (
        status = 'PROCESSING'
        AND updated_at <= NOW() - INTERVAL '10 minutes'
    )
    ORDER BY created_at
    LIMIT :batchSize
    FOR UPDATE SKIP LOCKED
    """, nativeQuery = true)
    List<PrescriptionDeliveryOutbox> findPendingForUpdate(
            @Param("batchSize") int batchSize
    );

    boolean existsByPrescriptionIdAndStatusIn(
            UUID prescriptionId,
            java.util.Collection<DeliveryStatus> statuses
    );

    Optional<PrescriptionDeliveryOutbox> findByTwilioMessageSid(
            String twilioMessageSid
    );

    Optional<PrescriptionDeliveryOutbox>
    findFirstByPrescriptionIdOrderByCreatedAtDesc(UUID prescriptionId);
}
