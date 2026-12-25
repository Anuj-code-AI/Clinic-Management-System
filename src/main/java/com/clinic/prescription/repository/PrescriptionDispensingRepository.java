package com.clinic.prescription.repository;

import com.clinic.prescription.entity.PrescriptionDispensing;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface PrescriptionDispensingRepository extends JpaRepository<PrescriptionDispensing, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from PrescriptionDispensing d where d.id = :id")
    Optional<PrescriptionDispensing> findByIdForUpdate(@Param("id") UUID id);
    boolean existsByOriginalDispensingId(UUID originalDispensingId);
    List<PrescriptionDispensing> findByPrescriptionItem_IdOrderByCreatedAtDesc(UUID prescriptionItemId);
}
