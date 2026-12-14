package com.clinic.outbox.repository;

import com.clinic.outbox.model.entity.PrescriptionDeliveryOutbox;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PrescriptionDeliveryOutboxRepository
        extends JpaRepository<PrescriptionDeliveryOutbox, UUID> {

    @Query(value = """
        SELECT *
        FROM prescription_delivery_outbox
        WHERE status = 'PENDING'
          AND next_attempt_at <= NOW()
        ORDER BY created_at
        LIMIT :batchSize
        FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    List<PrescriptionDeliveryOutbox> findPendingForUpdate(
            @Param("batchSize") int batchSize
    );
}
