package com.clinic.service;

import com.clinic.dto.response.DailyQueueCounterResponse;
import com.clinic.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;

import java.time.LocalDate;

public interface DailyQueueCounterService {

    Integer allocateNextNumber(
            LocalDate queueDate,
            CustomUserDetails principal,
            HttpServletRequest httpRequest
    );

    DailyQueueCounterResponse getCounter(LocalDate queueDate);
}
