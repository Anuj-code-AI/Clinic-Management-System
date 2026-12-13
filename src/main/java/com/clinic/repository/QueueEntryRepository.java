package com.clinic.repository;

import com.clinic.model.entity.QueueEntry;
import com.clinic.model.enums.QueueSource;
import com.clinic.model.enums.QueueStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface QueueEntryRepository
        extends JpaRepository<QueueEntry, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT q
        FROM QueueEntry q
        JOIN FETCH q.patient
        LEFT JOIN FETCH q.appointment
        WHERE q.id = :id
        """)
    Optional<QueueEntry> findByIdForUpdate(
            @Param("id") UUID id
    );

    @Query("""
        SELECT q
        FROM QueueEntry q
        JOIN FETCH q.patient p
        LEFT JOIN FETCH q.appointment a
        WHERE q.queueDate = :queueDate
          AND (:status IS NULL OR q.status = :status)
          AND (:source IS NULL OR q.source = :source)
          AND (
              :search IS NULL
              OR LOWER(p.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
              OR p.phone LIKE CONCAT('%', :search, '%')
          )
        ORDER BY q.queueNumber ASC
        """)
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
}