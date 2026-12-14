package com.clinic.repository;


import com.clinic.model.entity.DoctorAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public interface DoctorAvailabilityRepository
        extends JpaRepository<DoctorAvailability, UUID> {

    List<DoctorAvailability> findAllByOrderByDayOfWeekAscStartTimeAsc();

    @Query("""
        SELECT CASE WHEN COUNT(d) > 0 THEN TRUE ELSE FALSE END
        FROM DoctorAvailability d
        WHERE d.dayOfWeek = :dayOfWeek
          AND d.active = true
          AND d.startTime < :endTime
          AND d.endTime > :startTime
          AND (:excludeId IS NULL OR d.id <> :excludeId)
    """)
    boolean existsOverlappingAvailability(
            @Param("dayOfWeek") DayOfWeek dayOfWeek,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("excludeId") UUID excludeId
    );

    List<DoctorAvailability> findAllByDayOfWeekAndActiveTrueOrderByStartTimeAsc(
            DayOfWeek dayOfWeek
    );
}

