package com.clinic.appointment.repository;

import com.clinic.appointment.model.entity.Appointment;
import com.clinic.appointment.model.enums.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AppointmentRepository
        extends JpaRepository<Appointment, UUID> {

    @Query("""
        SELECT a.startTime
        FROM Appointment a
        WHERE a.appointmentDate = :date
          AND a.status IN :statuses
    """)
    List<LocalTime> findOccupiedStartTimes(
            @Param("date") LocalDate date,
            @Param("statuses") Collection<AppointmentStatus> statuses
    );

    boolean existsByAppointmentDateAndStartTimeAndStatusIn(
            LocalDate appointmentDate,
            LocalTime startTime,
            Collection<AppointmentStatus> statuses
    );
}
