package com.clinic.repository;

import com.clinic.model.entity.DailyQueueCounter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface DailyQueueCounterRepository
        extends JpaRepository<DailyQueueCounter, LocalDate> {
}
