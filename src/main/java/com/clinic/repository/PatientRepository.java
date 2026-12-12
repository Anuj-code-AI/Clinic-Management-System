package com.clinic.repository;

import com.clinic.model.entity.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PatientRepository extends JpaRepository<Patient, UUID> {

    @Query("""
        SELECT p FROM Patient p
        WHERE (:search IS NULL OR
               LOWER(p.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR
               p.phone LIKE CONCAT('%', :search, '%'))
        AND (:active IS NULL OR p.active = :active)
        """)
    Page<Patient> searchPatients(
            @Param("search") String search,
            @Param("active") Boolean active,
            Pageable pageable
    );

    Optional<Patient> findByIdAndActiveTrue(UUID id);
}