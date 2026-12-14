package com.clinic.booking.controller;

import com.clinic.appointment.service.AppointmentAvailabilityService;
import com.clinic.booking.dto.response.AvailableSlotsResponse;
import com.clinic.payload.ApiResponse;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/booking/availability")
@RequiredArgsConstructor
@Validated
public class BookingAvailabilityController {

    private final AppointmentAvailabilityService availabilityService;

    @GetMapping
    public ResponseEntity<ApiResponse<AvailableSlotsResponse>> getAvailableSlots(
            @RequestParam
            @NotNull
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date
    ) {

        AvailableSlotsResponse response =
                availabilityService.getAvailableSlots(date);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Available appointment slots retrieved successfully",
                        response
                )
        );
    }
}