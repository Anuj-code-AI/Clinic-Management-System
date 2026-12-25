package com.clinic.service;

import com.clinic.audit.service.AuditLogService;
import com.clinic.dto.response.DailyQueueCounterResponse;
import com.clinic.model.entity.DailyQueueCounter;
import com.clinic.repository.DailyQueueCounterRepository;
import com.clinic.security.CustomUserDetails;
import com.clinic.util.ClientIpResolver;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DailyQueueCounterServiceImpl
        implements DailyQueueCounterService {

    private final DailyQueueCounterRepository counterRepository;
    private final AuditLogService auditLogService;
    private final EntityManager entityManager;
    private final ClientIpResolver clientIpResolver;

    @Override
    @Transactional
    public Integer allocateNextNumber(
            LocalDate queueDate,
            CustomUserDetails principal,
            HttpServletRequest httpRequest) {

        Objects.requireNonNull(queueDate, "Queue date is required");
        Objects.requireNonNull(principal, "Authenticated user is required");

        Number result = (Number) entityManager
                .createNativeQuery("""
                    INSERT INTO daily_queue_counters (
                        queue_date,
                        last_allocated_number,
                        updated_at
                    )
                    VALUES (
                        :queueDate,
                        1,
                        CURRENT_TIMESTAMP
                    )
                    ON CONFLICT (queue_date)
                    DO UPDATE SET
                        last_allocated_number =
                            daily_queue_counters.last_allocated_number + 1,
                        updated_at = CURRENT_TIMESTAMP
                    RETURNING last_allocated_number
                    """)
                .setParameter("queueDate", queueDate)
                .getSingleResult();

        Integer allocatedNumber = result.intValue();

        auditLogService.recordBusinessEvent(
                principal.getId(),
                principal.getUsername(),
                "QUEUE_NUMBER_ALLOCATED",
                "DAILY_QUEUE_COUNTER",
                queueDate.toString(),
                getClientIp(httpRequest),
                "Allocated queue number " + allocatedNumber
                        + " for date " + queueDate
        );

        return allocatedNumber;
    }

    @Override
    public DailyQueueCounterResponse getCounter(LocalDate queueDate) {

        Objects.requireNonNull(queueDate, "Queue date is required");

        Integer lastAllocatedNumber = counterRepository
                .findById(queueDate)
                .map(DailyQueueCounter::getLastAllocatedNumber)
                .orElse(0);

        return new DailyQueueCounterResponse(
                queueDate,
                lastAllocatedNumber
        );
    }

    private String getClientIp(HttpServletRequest request) {
        return clientIpResolver.resolveClientIp(request);
    }
}
