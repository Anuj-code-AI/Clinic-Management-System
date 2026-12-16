package com.clinic.repository;

import com.clinic.model.entity.QueueEntry;
import com.clinic.model.enums.QueueSource;
import com.clinic.model.enums.QueueStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QueueEntryRepository
        extends JpaRepository<QueueEntry, UUID> {

    @Query(value = """
    SELECT *
    FROM queue_entries
    WHERE id = :id
    FOR UPDATE
    """, nativeQuery = true)
    Optional<QueueEntry> findByIdForUpdate(
            @Param("id") UUID id
    );;

    @Query(
            value = """
                SELECT q
                FROM QueueEntry q
                JOIN FETCH q.patient p
                LEFT JOIN FETCH q.appointment a
                WHERE q.queueDate = :queueDate
                  AND (:status IS NULL OR q.status = :status)
                  AND (:source IS NULL OR q.source = :source)
                  AND (
                      :search IS NULL
                      OR LOWER(p.fullName) LIKE :search
                      OR p.phone LIKE :search
                  )
                """,
            countQuery = """
                SELECT COUNT(q)
                FROM QueueEntry q
                JOIN q.patient p
                WHERE q.queueDate = :queueDate
                  AND (:status IS NULL OR q.status = :status)
                  AND (:source IS NULL OR q.source = :source)
                  AND (
                      :search IS NULL
                      OR LOWER(p.fullName) LIKE :search
                      OR p.phone LIKE :search
                  )
                """
    )
    Page<QueueEntry> searchQueue(
            @Param("queueDate") LocalDate queueDate,
            @Param("status") QueueStatus status,
            @Param("source") QueueSource source,
            @Param("search") String search,
            Pageable pageable
    );

    boolean existsByQueueDateAndStatus(
            LocalDate queueDate,
            QueueStatus status
    );

    @Query(value = """
    SELECT qe.*
    FROM queue_entries qe
    JOIN appointments a ON a.id = qe.appointment_id
    WHERE qe.status = 'RESERVED'
      AND qe.appointment_id IS NOT NULL
      AND a.status IN ('BOOKED', 'CONFIRMED')
      AND (
          (a.appointment_date + a.start_time)
          AT TIME ZONE :timezone
      ) + (:graceMinutes * INTERVAL '1 minute') <= :now
    ORDER BY qe.queue_date, qe.queue_number
    LIMIT :batchSize
    FOR UPDATE OF qe SKIP LOCKED
    """, nativeQuery = true)
    List<QueueEntry> findExpiredReservationsForUpdate(
            @Param("now") OffsetDateTime now,
            @Param("timezone") String timezone,
            @Param("graceMinutes") int graceMinutes,
            @Param("batchSize") int batchSize
    );
}