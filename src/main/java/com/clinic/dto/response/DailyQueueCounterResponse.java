package com.clinic.dto.response;

import java.time.LocalDate;

public record DailyQueueCounterResponse(
        LocalDate queueDate,
        Integer lastAllocatedNumber
) {}
