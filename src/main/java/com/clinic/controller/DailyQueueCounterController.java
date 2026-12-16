package com.clinic.controller;

import com.clinic.dto.response.DailyQueueCounterResponse;
import com.clinic.payload.ApiResponse;
import com.clinic.service.DailyQueueCounterService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/queue-counters")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasAnyRole('DOCTOR', 'STAFF')")
public class DailyQueueCounterController {

    private final DailyQueueCounterService counterService;

    @GetMapping("/{queueDate}")
    public ResponseEntity<ApiResponse<DailyQueueCounterResponse>> getCounter(
            @PathVariable
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate queueDate) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Queue loaded successfully",
                        counterService.getCounter(queueDate)
                )
        );
    }
}
