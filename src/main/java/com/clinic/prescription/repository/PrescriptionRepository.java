package com.clinic.prescription.repository;

import com.clinic.prescription.entity.Prescription;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PrescriptionRepository
        extends JpaRepository<Prescription, UUID> {

    boolean existsByQueueEntry_Id(UUID queueEntryId);

    @EntityGraph(attributePaths = {
            "items", "patient", "doctor", "queueEntry"
    })
    Optional<Prescription> findByQueueEntry_Id(UUID queueEntryId);

    @EntityGraph(attributePaths = {
            "items", "patient", "doctor", "queueEntry"
    })
    @Query("""
        SELECT p
        FROM Prescription p
        WHERE p.id = :id
        """)
    Optional<Prescription> findDetailedById(@Param("id") UUID id);

    @EntityGraph(attributePaths = {
            "patient", "doctor", "queueEntry"
    })
    Page<Prescription> findByPatient_Id(UUID patientId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT p
        FROM Prescription p
        WHERE p.id = :id
        """)
    Optional<Prescription> findByIdForUpdate(@Param("id") UUID id);
}