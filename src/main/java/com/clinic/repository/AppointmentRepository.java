package com.clinic.repository;

import com.clinic.model.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AppointmentRepository
        extends JpaRepository<Appointment, UUID> {
}
