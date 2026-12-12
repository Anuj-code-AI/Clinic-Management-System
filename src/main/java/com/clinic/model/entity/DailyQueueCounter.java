package com.clinic.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "daily_queue_counters")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DailyQueueCounter {

    @Id
    @Column(name = "queue_date", nullable = false)
    private LocalDate queueDate;

    @Column(name = "last_allocated_number", nullable = false)
    private int lastAllocatedNumber;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static DailyQueueCounter create(LocalDate queueDate) {
        DailyQueueCounter counter = new DailyQueueCounter();
        counter.queueDate = queueDate;
        counter.lastAllocatedNumber = 0;
        counter.updatedAt = Instant.now();
        return counter;
    }
}
