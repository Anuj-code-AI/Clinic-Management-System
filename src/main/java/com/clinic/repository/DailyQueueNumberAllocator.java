package com.clinic.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;

@Repository
@RequiredArgsConstructor
public class DailyQueueNumberAllocator {

    private final JdbcTemplate jdbcTemplate;

    public int allocateNextNumber(LocalDate queueDate) {

        String sql = """
            INSERT INTO daily_queue_counters (
                queue_date,
                last_allocated_number,
                updated_at
            )
            VALUES (?, 1, CURRENT_TIMESTAMP)

            ON CONFLICT (queue_date)
            DO UPDATE SET
                last_allocated_number =
                    daily_queue_counters.last_allocated_number + 1,
                updated_at = CURRENT_TIMESTAMP

            RETURNING last_allocated_number
            """;

        Integer allocatedNumber = jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                queueDate
        );

        if (allocatedNumber == null) {
            throw new IllegalStateException(
                    "Failed to allocate queue number"
            );
        }

        return allocatedNumber;
    }
}